package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.sign.TotpUtils;
import com.yu.system.domain.SysUserMfa;
import com.yu.system.mapper.SysUserMfaMapper;

/**
 * 用户 MFA 服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>MFA 状态直接决定登录是否强制二次校验，本类覆盖绑定、确认、校验和解绑状态机，
 * 并钉住“已启用 MFA 不能被重新发起绑定直接降级”的安全边界。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysUserMfaServiceImplTest
{
    @Mock
    private SysUserMfaMapper sysUserMfaMapper;

    @InjectMocks
    private SysUserMfaServiceImpl mfaService;

    @Test
    @DisplayName("启用状态与详情：空用户 ID 不查库，已启用状态才返回 true")
    void isEnabledAndGetByUserId_handleNullAndStatus()
    {
        assertFalse(mfaService.isEnabled(null));
        assertNull(mfaService.getByUserId(null));
        verifyNoInteractions(sysUserMfaMapper);

        SysUserMfa pending = mfa(7L, "SECRET", SysUserMfa.STATUS_PENDING);
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(pending);
        assertFalse(mfaService.isEnabled(7L));
        assertSame(pending, mfaService.getByUserId(7L));

        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_ENABLED));
        assertTrue(mfaService.isEnabled(7L));
    }

    @Test
    @DisplayName("发起绑定：生成密钥并保存待确认记录")
    void startBind_persistsPendingSecret()
    {
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(TotpUtils::generateSecret).thenReturn("GENERATED");

            String secret = mfaService.startBind(7L);

            assertEquals("GENERATED", secret);
            ArgumentCaptor<SysUserMfa> captor = ArgumentCaptor.forClass(SysUserMfa.class);
            verify(sysUserMfaMapper).insertOrUpdate(captor.capture());
            SysUserMfa saved = captor.getValue();
            assertEquals(7L, saved.getUserId());
            assertEquals("GENERATED", saved.getSecret());
            assertEquals(SysUserMfa.STATUS_PENDING, saved.getStatus());
            assertNotNull(saved.getCreateTime());
        }
    }

    @Test
    @DisplayName("发起绑定：已启用 MFA 时拒绝覆盖，避免二次因子被降级")
    void startBind_enabledMfaIsRejected()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_ENABLED));

        ServiceException ex = assertThrows(ServiceException.class, () -> mfaService.startBind(7L));

        assertTrue(ex.getMessage().contains("已启用"));
        verify(sysUserMfaMapper, never()).insertOrUpdate(any());
    }

    @Test
    @DisplayName("确认绑定：无记录或空密钥时失败且不写入")
    void confirmBind_missingRecordOrSecretFails()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(null, mfa(7L, null, SysUserMfa.STATUS_PENDING));

        assertFalse(mfaService.confirmBind(7L, "123456"));
        assertFalse(mfaService.confirmBind(7L, "123456"));

        verify(sysUserMfaMapper, never()).insertOrUpdate(any());
    }

    @Test
    @DisplayName("确认绑定：口令错误时保持待确认，不写库")
    void confirmBind_invalidCodeDoesNotEnable()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_PENDING));
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(() -> TotpUtils.verify("SECRET", "000000")).thenReturn(false);

            assertFalse(mfaService.confirmBind(7L, "000000"));

            verify(sysUserMfaMapper, never()).insertOrUpdate(any());
        }
    }

    @Test
    @DisplayName("确认绑定：口令正确后启用并记录绑定时间")
    void confirmBind_validCodeEnablesMfa()
    {
        SysUserMfa pending = mfa(7L, "SECRET", SysUserMfa.STATUS_PENDING);
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(pending);
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(() -> TotpUtils.verify("SECRET", "123456")).thenReturn(true);

            assertTrue(mfaService.confirmBind(7L, "123456"));

            assertEquals(SysUserMfa.STATUS_ENABLED, pending.getStatus());
            assertNotNull(pending.getBindTime());
            assertNotNull(pending.getUpdateTime());
            verify(sysUserMfaMapper).insertOrUpdate(pending);
        }
    }

    @Test
    @DisplayName("登录校验：未绑定或未启用时直接失败")
    void verifyCode_missingOrDisabledFails()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(null, mfa(7L, "SECRET", SysUserMfa.STATUS_PENDING));

        assertFalse(mfaService.verifyCode(7L, "123456"));
        assertFalse(mfaService.verifyCode(7L, "123456"));
    }

    @Test
    @DisplayName("登录校验：已启用时按 TOTP 结果返回")
    void verifyCode_enabledDelegatesToTotp()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_ENABLED));
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(() -> TotpUtils.verify("SECRET", "123456")).thenReturn(true);
            totp.when(() -> TotpUtils.verify("SECRET", "000000")).thenReturn(false);

            assertTrue(mfaService.verifyCode(7L, "123456"));
            assertFalse(mfaService.verifyCode(7L, "000000"));
        }
    }

    @Test
    @DisplayName("解绑：无记录返回 false，不执行删除")
    void unbind_missingRecordFails()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(null);

        assertFalse(mfaService.unbind(7L, "123456"));

        verify(sysUserMfaMapper, never()).deleteByUserId(any());
    }

    @Test
    @DisplayName("解绑：已启用但口令错误时拒绝删除")
    void unbind_enabledWithInvalidCodeFails()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_ENABLED));
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(() -> TotpUtils.verify("SECRET", "000000")).thenReturn(false);

            assertFalse(mfaService.unbind(7L, "000000"));

            verify(sysUserMfaMapper, never()).deleteByUserId(any());
        }
    }

    @Test
    @DisplayName("解绑：已启用且口令正确时删除绑定")
    void unbind_enabledWithValidCodeDeletes()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_ENABLED));
        try (MockedStatic<TotpUtils> totp = mockStatic(TotpUtils.class))
        {
            totp.when(() -> TotpUtils.verify("SECRET", "123456")).thenReturn(true);

            assertTrue(mfaService.unbind(7L, "123456"));

            verify(sysUserMfaMapper).deleteByUserId(7L);
        }
    }

    @Test
    @DisplayName("解绑：待确认记录允许直接撤销，不要求有效 TOTP")
    void unbind_pendingCanBeCancelledWithoutValidCode()
    {
        when(sysUserMfaMapper.selectByUserId(7L)).thenReturn(mfa(7L, "SECRET", SysUserMfa.STATUS_PENDING));

        assertTrue(mfaService.unbind(7L, null));

        verify(sysUserMfaMapper).deleteByUserId(7L);
    }

    private static SysUserMfa mfa(Long userId, String secret, String status)
    {
        SysUserMfa mfa = new SysUserMfa();
        mfa.setUserId(userId);
        mfa.setSecret(secret);
        mfa.setStatus(status);
        return mfa;
    }
}
