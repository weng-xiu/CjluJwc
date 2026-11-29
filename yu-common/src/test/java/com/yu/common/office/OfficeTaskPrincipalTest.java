package com.yu.common.office;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.alibaba.fastjson2.JSON;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;

/**
 * 异步任务最小身份快照测试：数据权限可还原，敏感登录信息不落库。
 */
class OfficeTaskPrincipalTest
{
    @Test
    @DisplayName("快照固化用户、角色数据范围与权限，且不包含会话敏感信息")
    void capture_restoresDataScopeWithoutCredentials()
    {
        SysRole role = new SysRole();
        role.setRoleId(10L);
        role.setRoleKey("teacher");
        role.setDataScope("2");
        role.setStatus("0");
        role.setDeptIds(new Long[] {100L, 101L});
        role.setPermissions(new LinkedHashSet<>(Set.of("aem:gradeRecord:import")));

        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setDeptId(100L);
        user.setUserName("tester");
        user.setStatus("0");
        user.setDelFlag("0");
        user.setUserCategory("teacher");
        user.setIdentityId(20L);
        user.setTeacherCode("T-001");
        user.setPassword("hashed-password");
        user.setEmail("tester@example.com");
        user.setPhonenumber("13800000000");
        user.setRoles(List.of(role));

        LoginUser loginUser = new LoginUser(1L, 100L, user,
                new LinkedHashSet<>(Set.of("aem:gradeRecord:import")));
        OfficeTaskPrincipal principal = OfficeTaskPrincipal.capture(loginUser);

        role.setDataScope("1");
        role.getDeptIds()[0] = 999L;
        role.getPermissions().clear();
        loginUser.getPermissions().clear();

        LoginUser restored = principal.toLoginUser();
        assertEquals(1L, restored.getUserId());
        assertEquals(100L, restored.getDeptId());
        assertEquals("tester", restored.getUsername());
        assertTrue(restored.getPermissions().contains("aem:gradeRecord:import"));
        assertNull(restored.getUser().getPassword());
        assertNull(restored.getUser().getEmail());
        assertNull(restored.getUser().getPhonenumber());

        SysRole restoredRole = restored.getUser().getRoles().get(0);
        assertEquals("2", restoredRole.getDataScope());
        assertArrayEquals(new Long[] {100L, 101L}, restoredRole.getDeptIds());
        assertTrue(restoredRole.getPermissions().contains("aem:gradeRecord:import"));

        String json = JSON.toJSONString(principal);
        assertFalse(json.contains("hashed-password"));
        assertFalse(json.contains("tester@example.com"));
        assertFalse(json.contains("13800000000"));
    }

    @Test
    @DisplayName("未登录或缺少用户主体时拒绝捕获")
    void capture_rejectsMissingPrincipal()
    {
        assertThrows(IllegalArgumentException.class, () -> OfficeTaskPrincipal.capture(null));
        assertThrows(IllegalArgumentException.class,
                () -> OfficeTaskPrincipal.capture(new LoginUser(1L, 2L, null, Set.of())));
    }
}
