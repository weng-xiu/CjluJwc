package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysNotifyLog;
import com.yu.system.mapper.SysNotifyLogMapper;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.notify.SmsSender;
import com.yu.system.notify.ThirdPartyNotifySender;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysMessageServiceImpl;

/**
 * 多渠道通知服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>站内信必须恒送达且不依赖收件人扩展资料；邮件、短信渠道各自留痕，任一渠道失败
 * 不得阻断其他渠道。SMTP 通过构造拦截验证，不连接真实邮件服务器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysNotifyServiceImplTest
{
    @Mock
    private SysMessageServiceImpl sysMessageService;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private SmsSender smsSender;

    @Mock
    private ThirdPartyNotifySender thirdPartyNotifySender;

    @Mock
    private SysNotifyLogMapper sysNotifyLogMapper;

    @InjectMocks
    private SysNotifyServiceImpl notifyService;

    @Test
    @DisplayName("空接收人：直接返回，不写消息也不查询用户")
    void notifyUser_nullReceiverDoesNothing()
    {
        notifyService.notifyUserSite(null, "3", "标题", "正文", "test", 1L);

        verifyNoInteractions(sysMessageService, sysUserMapper, configService, smsSender, sysNotifyLogMapper);
    }

    @Test
    @DisplayName("仅站内信：恒送达并成功留痕，不产生无用用户查询")
    void notifyUserSite_sendsWithoutUserLookup()
    {
        notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L);

        ArgumentCaptor<SysMessage> messageCaptor = ArgumentCaptor.forClass(SysMessage.class);
        verify(sysMessageService).sendMessage(messageCaptor.capture());
        SysMessage message = messageCaptor.getValue();
        assertEquals(7L, message.getReceiverId());
        assertEquals("3", message.getMsgType());
        assertEquals("标题", message.getTitle());
        assertEquals("正文", message.getContent());
        assertEquals("test", message.getBusinessType());
        assertEquals(1L, message.getBusinessId());
        assertEquals("system", message.getCreateBy());
        assertEquals("0", onlyLog(1).getStatus());
        verify(configService).selectConfigByKey("sys.notify.thirdparty.enabled");
        verifyNoInteractions(sysUserMapper, smsSender, thirdPartyNotifySender);
    }

    @Test
    @DisplayName("站内信异常：写失败留痕且不向调用方抛出")
    void notifyUserSite_failureIsLoggedAndSwallowed()
    {
        doThrow(new IllegalStateException("message down")).when(sysMessageService).sendMessage(any());

        assertDoesNotThrow(() -> notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L));

        SysNotifyLog log = onlyLog(1);
        assertEquals("site", log.getChannel());
        assertEquals("1", log.getStatus());
        assertEquals("message down", log.getErrorMsg());
    }

    @Test
    @DisplayName("渠道开关关闭：只发送站内信，不查询邮箱手机号")
    void notifyUser_disabledChannelsSkipUserLookup()
    {
        when(configService.selectConfigByKey("sys.notify.mail.enabled")).thenReturn("false");
        when(configService.selectConfigByKey("sys.notify.sms.enabled")).thenReturn("false");

        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, true, true);

        assertEquals("0", onlyLog(1).getStatus());
        verifyNoInteractions(sysUserMapper, smsSender);
    }

    @Test
    @DisplayName("短信渠道：使用用户手机号发送，成功状态写入留痕")
    void notifyUser_smsSuccessUsesPhoneAndLogs() throws Exception
    {
        SysUser user = new SysUser();
        user.setPhonenumber("13800000000");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.sms.enabled")).thenReturn("true");
        when(smsSender.send("13800000000", "标题：正文")).thenReturn(true);

        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, false, true);

        List<SysNotifyLog> logs = captureLogs(2);
        assertEquals("0", channel(logs, "site").getStatus());
        SysNotifyLog sms = channel(logs, "sms");
        assertEquals("0", sms.getStatus());
        assertEquals("13800000000", sms.getTarget());
        verify(configService, never()).selectConfigByKey("sys.notify.mail.enabled");
    }

    @Test
    @DisplayName("邮件目标缺失：写跳过留痕，不构建 SMTP 发送器")
    void notifyUser_mailWithoutEmailIsSkipped()
    {
        when(sysUserMapper.selectUserById(7L)).thenReturn(new SysUser());
        when(configService.selectConfigByKey("sys.notify.mail.enabled")).thenReturn("true");

        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, true, false);

        SysNotifyLog mail = channel(captureLogs(2), "mail");
        assertEquals("2", mail.getStatus());
        assertEquals("接收人邮箱为空", mail.getErrorMsg());
    }

    @Test
    @DisplayName("SMTP 未配置：邮件写跳过留痕，站内信仍成功")
    void notifyUser_mailWithoutSmtpHostIsSkipped()
    {
        SysUser user = new SysUser();
        user.setEmail("user@example.com");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.mail.enabled")).thenReturn("true");

        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, true, false);

        List<SysNotifyLog> logs = captureLogs(2);
        assertEquals("0", channel(logs, "site").getStatus());
        SysNotifyLog mail = channel(logs, "mail");
        assertEquals("2", mail.getStatus());
        assertTrue(mail.getErrorMsg().contains("SMTP未配置"));
    }

    @Test
    @DisplayName("邮件发送：配置 trim、非法端口回落、SSL 与 UTF-8 参数生效")
    void notifyUser_mailBuildsConfiguredSender()
    {
        SysUser user = new SysUser();
        user.setEmail("user@example.com");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.mail.enabled")).thenReturn("true");
        when(configService.selectConfigByKey("sys.notify.mail.host")).thenReturn(" smtp.example.com ");
        when(configService.selectConfigByKey("sys.notify.mail.port")).thenReturn("bad");
        when(configService.selectConfigByKey("sys.notify.mail.username")).thenReturn("smtp-user");
        when(configService.selectConfigByKey("sys.notify.mail.password")).thenReturn("secret");
        when(configService.selectConfigByKey("sys.notify.mail.from")).thenReturn("");
        when(configService.selectConfigByKey("sys.notify.mail.ssl")).thenReturn("true");

        try (MockedConstruction<JavaMailSenderImpl> construction = mockConstruction(JavaMailSenderImpl.class, (sender, context) -> {
            when(sender.getJavaMailProperties()).thenReturn(new Properties());
            when(sender.getUsername()).thenReturn("smtp-user");
        }))
        {
            notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, true, false);

            assertEquals(1, construction.constructed().size());
            JavaMailSenderImpl sender = construction.constructed().get(0);
            verify(sender).setHost("smtp.example.com");
            verify(sender).setPort(25);
            verify(sender).setUsername("smtp-user");
            verify(sender).setPassword("secret");
            verify(sender).setDefaultEncoding("UTF-8");
            ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(sender).send(mailCaptor.capture());
            SimpleMailMessage mail = mailCaptor.getValue();
            assertEquals("user@example.com", mail.getTo()[0]);
            assertEquals("smtp-user", mail.getFrom());
            assertEquals("标题", mail.getSubject());
            assertEquals("正文", mail.getText());
            Properties props = sender.getJavaMailProperties();
            assertEquals("smtp", props.getProperty("mail.transport.protocol"));
            assertEquals("true", props.getProperty("mail.smtp.ssl.enable"));
            assertEquals("5000", props.getProperty("mail.smtp.timeout"));
        }
        assertEquals("0", channel(captureLogs(2), "mail").getStatus());
    }

    @Test
    @DisplayName("渠道隔离：邮件发送异常不阻断短信，短信成功仍留痕")
    void notifyUser_mailFailureDoesNotBlockSms() throws Exception
    {
        SysUser user = new SysUser();
        user.setEmail("user@example.com");
        user.setPhonenumber("13800000000");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.mail.enabled")).thenReturn("true");
        when(configService.selectConfigByKey("sys.notify.mail.host")).thenReturn("smtp.example.com");
        when(configService.selectConfigByKey("sys.notify.sms.enabled")).thenReturn("true");
        when(smsSender.send("13800000000", "标题：正文")).thenReturn(true);

        try (MockedConstruction<JavaMailSenderImpl> construction = mockConstruction(JavaMailSenderImpl.class, (sender, context) -> {
            when(sender.getJavaMailProperties()).thenReturn(new Properties());
            when(sender.getUsername()).thenReturn("smtp-user");
            doThrow(new IllegalStateException("smtp down")).when(sender).send(any(SimpleMailMessage.class));
        }))
        {
            notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, true, true);

            assertEquals(1, construction.constructed().size());
        }
        List<SysNotifyLog> logs = captureLogs(3);
        assertEquals("0", channel(logs, "site").getStatus());
        assertEquals("1", channel(logs, "mail").getStatus());
        assertEquals("smtp down", channel(logs, "mail").getErrorMsg());
        assertEquals("0", channel(logs, "sms").getStatus());
    }

    @Test
    @DisplayName("短信网关返回失败与异常分别写失败原因")
    void notifyUser_smsFailurePathsAreLogged() throws Exception
    {
        SysUser user = new SysUser();
        user.setPhonenumber("13800000000");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.sms.enabled")).thenReturn("true");
        when(smsSender.send("13800000000", "标题：正文")).thenReturn(false).thenThrow(new IllegalStateException("sms down"));

        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, false, true);
        notifyService.notifyUser(7L, "3", "标题", "正文", "test", 1L, false, true);

        List<SysNotifyLog> smsLogs = captureLogs(4).stream()
                .filter(log -> "sms".equals(log.getChannel())).toList();
        assertEquals(2, smsLogs.size());
        assertEquals("1", smsLogs.get(0).getStatus());
        assertEquals("网关返回失败", smsLogs.get(0).getErrorMsg());
        assertEquals("1", smsLogs.get(1).getStatus());
        assertEquals("sms down", smsLogs.get(1).getErrorMsg());
    }

    @Test
    @DisplayName("留痕自身失败不阻断通知，错误信息截断到 480 字符")
    void notifyUser_logFailureIsSwallowedAndErrorTruncated()
    {
        String longError = "x".repeat(600);
        doThrow(new IllegalStateException(longError)).when(sysMessageService).sendMessage(any());
        doThrow(new IllegalStateException("log down")).when(sysNotifyLogMapper).insertSysNotifyLog(any());

        assertDoesNotThrow(() -> notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L));

        ArgumentCaptor<SysNotifyLog> captor = ArgumentCaptor.forClass(SysNotifyLog.class);
        verify(sysNotifyLogMapper).insertSysNotifyLog(captor.capture());
        assertEquals(480, captor.getValue().getErrorMsg().length());
    }

    @Test
    @DisplayName("F8 第三方消息：开启后按收件人账号推送并记录实际渠道")
    void notifyUser_thirdPartySuccessUsesUserNameAndLogs() throws Exception
    {
        SysUser user = new SysUser();
        user.setUserName("zhangsan");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.thirdparty.enabled")).thenReturn("true");
        when(thirdPartyNotifySender.send("zhangsan", "标题", "正文")).thenReturn("wecom");

        notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L);

        List<SysNotifyLog> logs = captureLogs(2);
        assertEquals("0", channel(logs, "site").getStatus());
        SysNotifyLog wecom = channel(logs, "wecom");
        assertEquals("0", wecom.getStatus());
        assertEquals("zhangsan", wecom.getTarget());
        verify(thirdPartyNotifySender).send("zhangsan", "标题", "正文");
    }

    @Test
    @DisplayName("F8 第三方消息：发送失败写失败留痕且不阻断站内信")
    void notifyUser_thirdPartyFailureIsLoggedAndSwallowed() throws Exception
    {
        SysUser user = new SysUser();
        user.setUserName("zhangsan");
        when(sysUserMapper.selectUserById(7L)).thenReturn(user);
        when(configService.selectConfigByKey("sys.notify.thirdparty.enabled")).thenReturn("true");
        when(thirdPartyNotifySender.send("zhangsan", "标题", "正文")).thenThrow(new IllegalStateException("wecom down"));

        assertDoesNotThrow(() -> notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L));

        List<SysNotifyLog> logs = captureLogs(2);
        assertEquals("0", channel(logs, "site").getStatus());
        SysNotifyLog thirdparty = channel(logs, "thirdparty");
        assertEquals("1", thirdparty.getStatus());
        assertEquals("wecom down", thirdparty.getErrorMsg());
    }

    @Test
    @DisplayName("F8 第三方消息：收件人账号缺失时写跳过留痕，不调用发送器")
    void notifyUser_thirdPartyWithoutUserNameIsSkipped()
    {
        when(configService.selectConfigByKey("sys.notify.thirdparty.enabled")).thenReturn("true");

        notifyService.notifyUserSite(7L, "3", "标题", "正文", "test", 1L);

        List<SysNotifyLog> logs = captureLogs(2);
        assertEquals("0", channel(logs, "site").getStatus());
        SysNotifyLog thirdparty = channel(logs, "thirdparty");
        assertEquals("2", thirdparty.getStatus());
        assertEquals("接收人账号为空", thirdparty.getErrorMsg());
        verifyNoInteractions(thirdPartyNotifySender);
    }

    @Test
    @DisplayName("通知留痕查询：原样委托 Mapper")
    void selectNotifyLogList_delegates()
    {
        SysNotifyLog query = new SysNotifyLog();
        List<SysNotifyLog> logs = List.of(new SysNotifyLog());
        when(sysNotifyLogMapper.selectSysNotifyLogList(query)).thenReturn(logs);

        assertSame(logs, notifyService.selectNotifyLogList(query));
    }

    private List<SysNotifyLog> captureLogs(int count)
    {
        ArgumentCaptor<SysNotifyLog> captor = ArgumentCaptor.forClass(SysNotifyLog.class);
        verify(sysNotifyLogMapper, times(count)).insertSysNotifyLog(captor.capture());
        return captor.getAllValues();
    }

    private SysNotifyLog onlyLog(int count)
    {
        List<SysNotifyLog> logs = captureLogs(count);
        assertEquals(1, logs.size());
        return logs.get(0);
    }

    private static SysNotifyLog channel(List<SysNotifyLog> logs, String channel)
    {
        return logs.stream().filter(log -> channel.equals(log.getChannel())).findFirst().orElseThrow();
    }
}
