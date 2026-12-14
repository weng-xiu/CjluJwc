package com.yu.quartz.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.quartz.domain.SysJob;
import com.yu.system.domain.SysNotice;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 定时任务失败告警服务测试（G5 覆盖率爬坡 · V6.28 · yu-quartz）。
 *
 * <p>锁定真实规则：告警通知标题加前缀且超 50 字符截断、通知内容聚合任务名/分组/调用目标、
 * 异常信息非空才入正文且超 1000 字符截断、通知固定字段（类型=通知/状态=正常/创建人=scheduler）；
 * 告警自身写库失败仅记日志不向上抛（不影响调度主流程）。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JobFailureAlertServiceTest
{
    @Mock
    private SystemCollaborationFacade noticeService;

    @InjectMocks
    private JobFailureAlertService alertService;

    private SysJob job(String name, String group, String target)
    {
        SysJob j = new SysJob();
        j.setJobId(1L);
        j.setJobName(name);
        j.setJobGroup(group);
        j.setInvokeTarget(target);
        return j;
    }

    @Test
    @DisplayName("常规告警：写入一条通知，标题加前缀、固定字段正确、正文含任务要素与异常信息")
    void sendAlert_normal_buildsNotice()
    {
        SysJob j = job("每日成绩同步", "DEFAULT", "ryTask.ryParams('ry')");

        alertService.sendJobFailureAlert(j, "空指针异常");

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        SysNotice notice = captor.getValue();

        assertEquals("[任务告警] 每日成绩同步 执行失败", notice.getNoticeTitle());
        assertEquals("1", notice.getNoticeType(), "通知类型固定为 1=通知");
        assertEquals("0", notice.getStatus(), "通知状态固定为 0=正常");
        assertEquals("scheduler", notice.getCreateBy());
        String content = notice.getNoticeContent();
        assertTrue(content.contains("每日成绩同步"));
        assertTrue(content.contains("DEFAULT"));
        assertTrue(content.contains("ryTask.ryParams('ry')"));
        assertTrue(content.contains("空指针异常"), "非空异常信息应进入正文");
    }

    @Test
    @DisplayName("标题超长：超过 50 字符时按上限截断")
    void sendAlert_longTitle_truncatedTo50()
    {
        // 前缀「[任务告警] 」(6) + 名称(60) + 后缀「 执行失败」(5)，远超 50
        String longName = "超长任务名称".repeat(10);
        SysJob j = job(longName, "G", "t");

        alertService.sendJobFailureAlert(j, "err");

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        assertEquals(50, captor.getValue().getNoticeTitle().length(),
                "标题受 sys_notice Xss 50 字符限制，应截断到 50");
    }

    @Test
    @DisplayName("异常信息为空：正文不含异常信息段，仍正常写通知")
    void sendAlert_blankError_omitsErrorSection()
    {
        SysJob j = job("清理任务", "G", "cleanTask.run()");

        alertService.sendJobFailureAlert(j, "");

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        assertFalse(captor.getValue().getNoticeContent().contains("异常信息"),
                "空异常信息不应生成异常信息段");
    }

    @Test
    @DisplayName("异常信息超长：超过 1000 字符时按上限截断后入正文")
    void sendAlert_longError_truncatedTo1000()
    {
        SysJob j = job("任务", "G", "t");
        String longError = "X".repeat(1500);

        alertService.sendJobFailureAlert(j, longError);

        ArgumentCaptor<SysNotice> captor = ArgumentCaptor.forClass(SysNotice.class);
        verify(noticeService).insertNotice(captor.capture());
        // 正文包含恰好 1000 个连续 X（截断后），且不包含 1001 个
        String content = captor.getValue().getNoticeContent();
        assertTrue(content.contains("X".repeat(1000)));
        assertFalse(content.contains("X".repeat(1001)));
    }

    @Test
    @DisplayName("自身写库抛异常：被捕获不外溢，调用方无感知（保护调度主流程）")
    void sendAlert_noticeServiceThrows_swallowsException()
    {
        SysJob j = job("任务", "G", "t");
        doThrow(new RuntimeException("通知服务不可用")).when(noticeService)
                .insertNotice(any(SysNotice.class));

        assertDoesNotThrow(() -> alertService.sendJobFailureAlert(j, "err"));
        verify(noticeService).insertNotice(any(SysNotice.class));
    }

    @Test
    @DisplayName("任务对象字段为 null：不抛 NPE（字符串拼接把 null 当字面量，仍尝试写通知）")
    void sendAlert_nullFields_doesNotThrow()
    {
        SysJob j = new SysJob();

        assertDoesNotThrow(() -> alertService.sendJobFailureAlert(j, null));
        verify(noticeService).insertNotice(any(SysNotice.class));
    }
}
