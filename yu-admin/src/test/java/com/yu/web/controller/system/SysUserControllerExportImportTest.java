package com.yu.web.controller.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.system.facade.SystemUserFacade;

/**
 * 用户管理控制器 Excel 端点测试：导出、模板下载与导入回传。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class SysUserControllerExportImportTest
{
    @Mock
    private SystemUserFacade userService;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    private SysUserController controller()
    {
        SysUserController ctrl = new SysUserController();
        ReflectionTestUtils.setField(ctrl, "userService", userService);
        return ctrl;
    }

    private void loginAdmin()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @Test
    @DisplayName("export/importTemplate：构造 ExcelUtil 并委托查数/写模板")
    void exportAndImportTemplate()
    {
        when(userService.selectUserList(any(SysUser.class))).thenReturn(new ArrayList<>());
        MockHttpServletResponse response = new MockHttpServletResponse();

        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            SysUserController ctrl = controller();
            ctrl.export(response, new SysUser());
            ctrl.importTemplate(response);
            assertEquals(2, construction.constructed().size());
        }
        verify(userService).selectUserList(any(SysUser.class));
    }

    @Test
    @DisplayName("importData：解析文件、取当前登录名并回传导入结果")
    void importDataReturnsServiceMessage() throws Exception
    {
        loginAdmin();
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class, (mockObj, ctx) -> {
            when(mockObj.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>());
        }))
        {
            MultipartFile file = mock(MultipartFile.class);
            when(file.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
            when(userService.importUser(anyList(), eq(true), eq("admin"))).thenReturn("用户导入完成");

            AjaxResult result = controller().importData(file, true);

            assertTrue(result.isSuccess());
            assertEquals("用户导入完成", result.get(AjaxResult.MSG_TAG));
            verify(userService).importUser(anyList(), eq(true), eq("admin"));
        }
    }
}
