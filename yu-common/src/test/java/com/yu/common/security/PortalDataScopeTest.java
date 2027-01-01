package com.yu.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;

/**
 * 门户/自助端数据范围策略测试：本人归属强制收敛，按 ID 写操作越权拦截与管理员放行。
 */
class PortalDataScopeTest
{
    @AfterEach
    void clearContext()
    {
        SecurityContextHolder.clearContext();
    }

    private static void bindLoginUser(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserName(userId == 1L ? "admin" : "student");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));
    }

    /** 门户查询对象样例：客户端可自行传入 studentId，需被策略覆盖。 */
    private static final class Query
    {
        private Long studentId;

        Long getStudentId()
        {
            return studentId;
        }

        void setStudentId(Long studentId)
        {
            this.studentId = studentId;
        }
    }

    @Test
    @DisplayName("restrictToSelf：归属字段强制改写为当前登录用户并返回同一对象")
    void restrictToSelf_overridesClientValue()
    {
        bindLoginUser(7L);
        Query query = new Query();
        query.setStudentId(999L);

        Query returned = PortalDataScope.restrictToSelf(query, Query::setStudentId);

        assertSame(query, returned);
        assertEquals(7L, query.getStudentId(), "客户端伪造的归属 ID 必须被当前登录用户覆盖");
    }

    @Test
    @DisplayName("restrictToSelf：空查询或空写入器原样返回，不访问登录上下文")
    void restrictToSelf_nullSafe()
    {
        assertNull(PortalDataScope.restrictToSelf(null, Query::setStudentId));

        Query query = new Query();
        query.setStudentId(5L);
        assertSame(query, PortalDataScope.restrictToSelf(query, null));
        assertEquals(5L, query.getStudentId(), "写入器为空时不改动对象");
    }

    @Test
    @DisplayName("assertSelf：目标为空或属于当前登录用户时放行")
    void assertSelf_allowsSelfAndNullTarget()
    {
        bindLoginUser(7L);

        PortalDataScope.assertSelf(null);
        PortalDataScope.assertSelf(7L);
    }

    @Test
    @DisplayName("assertSelf：访问他人数据且非管理员时抛 403 业务异常")
    void assertSelf_rejectsOtherUserForNonAdmin()
    {
        bindLoginUser(7L);

        ServiceException ex = assertThrows(ServiceException.class, () -> PortalDataScope.assertSelf(8L));
        assertTrue(ex.getMessage().contains("无权访问他人数据"));
        assertEquals(403, ex.getCode());
    }

    @Test
    @DisplayName("assertSelf：管理员可访问任意用户数据")
    void assertSelf_allowsAdminForOtherUser()
    {
        bindLoginUser(1L);
        AtomicReference<Long> checked = new AtomicReference<>();
        checked.set(8L);

        PortalDataScope.assertSelf(checked.get());
    }
}
