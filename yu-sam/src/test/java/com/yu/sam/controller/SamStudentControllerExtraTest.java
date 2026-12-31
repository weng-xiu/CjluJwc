package com.yu.sam.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.service.impl.SamStudentServiceImpl;

/**
 * 学籍控制器补充测试：导出、模板下载、同步导入与异步导入文件校验。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class SamStudentControllerExtraTest
{
    @Mock
    private SamStudentServiceImpl samStudentService;

    @Mock
    private OfficeTaskService officeTaskService;

    @InjectMocks
    private SamStudentController controller;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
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

    private static MultipartFile file(long size) throws Exception
    {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
        if (size > 0)
        {
            when(file.getSize()).thenReturn(size);
        }
        return file;
    }

    @Test
    @DisplayName("export/importTemplate/importData：构造 ExcelUtil 并回传导入结果")
    void exportTemplateImport() throws Exception
    {
        loginAdmin();
        when(samStudentService.selectSamStudentList(any(SamStudent.class))).thenReturn(new ArrayList<>());
        when(samStudentService.importStudent(anyList(), eq("admin"), eq(true))).thenReturn("导入完成：1 条成功");
        MockHttpServletResponse resp = new MockHttpServletResponse();

        try (MockedConstruction<ExcelUtil> mc = mockConstruction(ExcelUtil.class, (m, c) ->
                when(m.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>())))
        {
            controller.export(resp, new SamStudent());
            controller.importTemplate(resp);
            AjaxResult imported = controller.importData(file(0), true);
            assertEquals("导入完成：1 条成功", imported.get(AjaxResult.MSG_TAG));
            assertEquals(3, mc.constructed().size());
        }
        verify(samStudentService).importStudent(anyList(), eq("admin"), eq(true));
    }

    @Test
    @DisplayName("importDataAsync：空文件与超过10MB文件拦截")
    void importDataAsyncRejectsInvalidFile() throws Exception
    {
        ServiceException empty = assertThrows(ServiceException.class,
                () -> controller.importDataAsync(null, true));
        assertTrue(empty.getMessage().contains("请选择要导入的学籍文件"));

        MultipartFile oversized = mock(MultipartFile.class);
        when(oversized.isEmpty()).thenReturn(false);
        when(oversized.getSize()).thenReturn(10L * 1024 * 1024 + 1);
        ServiceException tooLarge = assertThrows(ServiceException.class,
                () -> controller.importDataAsync(oversized, false));
        assertTrue(tooLarge.getMessage().contains("不能超过 10MB"));
    }
}
