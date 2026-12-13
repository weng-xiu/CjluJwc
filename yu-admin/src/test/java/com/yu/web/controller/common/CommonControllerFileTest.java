package com.yu.web.controller.common;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.file.DownloadOwnershipRegistry;
import com.yu.framework.config.ServerConfig;

/**
 * 通用上传下载接口单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>{@code CommonControllerMockMvcTest} 已覆盖下载归属校验的三条主线，
 * 这里补齐文件落盘这一侧：</p>
 * <p>① 非法文件名（含目录上跳/扩展名不在白名单）直接放弃，不读盘也不回 403；
 * ② 超管传 delete=true 才真的删件，普通账号即使传了也只记 warn；
 * ③ 目标文件已被清理时写响应失败只记日志，不能把 200 变成 500；
 * ④ 单文件/多文件上传成功回填 url、文件名与原始文件名，非法扩展名与空列表都走 error 分支；
 * ⑤ 本地资源下载按 profile 前缀解析，非法资源名同样放弃。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommonControllerFileTest
{
    private static final String FILE_NAME = "0f9c1b2e-7a44-4d3f-9c8e-2b1a5d6e7f80_导出报表.xlsx";

    private static final byte[] FILE_CONTENT = "excel-bytes".getBytes(StandardCharsets.UTF_8);

    @Mock
    private ServerConfig serverConfig;

    @InjectMocks
    private CommonController controller;

    @TempDir
    Path tempDir;

    private MockedStatic<SecurityUtils> security;

    private MockedStatic<DownloadOwnershipRegistry> ownership;

    private Object originalProfile;

    @BeforeEach
    void setUp() throws Exception
    {
        originalProfile = ReflectionTestUtils.getField(RuoYiConfig.class, "profile");
        ReflectionTestUtils.setField(RuoYiConfig.class, "profile", tempDir.toString());
        Files.createDirectories(tempDir.resolve("download"));
        Files.write(tempDir.resolve("download").resolve(FILE_NAME), FILE_CONTENT);

        security = mockStatic(SecurityUtils.class);
        ownership = mockStatic(DownloadOwnershipRegistry.class);
        when(serverConfig.getUrl()).thenReturn("http://localhost:8080");
    }

    @AfterEach
    void tearDown()
    {
        security.close();
        ownership.close();
        ReflectionTestUtils.setField(RuoYiConfig.class, "profile", originalProfile);
    }

    @Test
    @DisplayName("非法文件名：不读盘、不回 403，仅放弃本次下载")
    void downloadRejectsIllegalName()
    {
        admin(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.fileDownload("../../etc/passwd", false, response, new MockHttpServletRequest());

        assertEquals(200, response.getStatus());
        assertEquals(0, response.getContentAsByteArray().length);
    }

    @Test
    @DisplayName("非归属人：403 且不写文件内容")
    void downloadForbiddenForNonOwner()
    {
        admin(false);
        security.when(SecurityUtils::getUserId).thenReturn(3L);
        ownership.when(() -> DownloadOwnershipRegistry.isOwner(FILE_NAME, 3L)).thenReturn(false);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.fileDownload(FILE_NAME, false, response, new MockHttpServletRequest());

        assertEquals(403, response.getStatus());
        assertEquals(0, response.getContentAsByteArray().length);
    }

    @Test
    @DisplayName("超管下载并删除：内容写出后源文件被清理")
    void downloadDeletesForAdmin()
    {
        admin(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.fileDownload(FILE_NAME, true, response, new MockHttpServletRequest());

        assertArrayEquals(FILE_CONTENT, response.getContentAsByteArray());
        assertFalse(Files.exists(tempDir.resolve("download").resolve(FILE_NAME)), "超管 delete=true 应删源文件");
    }

    @Test
    @DisplayName("普通账号本人下载并传 delete=true：内容写出但源文件保留")
    void downloadIgnoresDeleteForNormalUser()
    {
        admin(false);
        security.when(SecurityUtils::getUserId).thenReturn(2L);
        ownership.when(() -> DownloadOwnershipRegistry.isOwner(FILE_NAME, 2L)).thenReturn(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.fileDownload(FILE_NAME, true, response, new MockHttpServletRequest());

        assertArrayEquals(FILE_CONTENT, response.getContentAsByteArray());
        assertTrue(Files.exists(tempDir.resolve("download").resolve(FILE_NAME)), "非超管的 delete 参数必须被忽略");
    }

    @Test
    @DisplayName("目标文件已被清理：写响应失败只记日志，不抛给调用方")
    void downloadMissingFileSwallowsError() throws Exception
    {
        admin(true);
        Files.delete(tempDir.resolve("download").resolve(FILE_NAME));
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.fileDownload(FILE_NAME, false, response, new MockHttpServletRequest());

        assertEquals(0, response.getContentAsByteArray().length);
    }

    @Test
    @DisplayName("单文件上传：回填 url/文件名/原始文件名，文件落到 profile/upload")
    void uploadSingleFile() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile("file", "成绩单.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", FILE_CONTENT);

        AjaxResult result = controller.uploadFile(file);

        assertEquals(200, result.get(AjaxResult.CODE_TAG));
        assertTrue(String.valueOf(result.get("url")).startsWith("http://localhost:8080/profile/upload/"));
        assertEquals("成绩单.xlsx", result.get("originalFilename"));
        assertEquals(1, uploadedFileCount());
    }

    @Test
    @DisplayName("单文件上传：扩展名不在白名单时返回 error 而不是抛异常")
    void uploadRejectsInvalidExtension() throws Exception
    {
        MockMultipartFile file = new MockMultipartFile("file", "tool.exe", "application/octet-stream", FILE_CONTENT);

        AjaxResult result = controller.uploadFile(file);

        assertNotEquals(200, result.get(AjaxResult.CODE_TAG));
        assertNotNull(result.get("msg"));
    }

    @Test
    @DisplayName("多文件上传：四个字段都以逗号拼接，文件全部落盘")
    void uploadMultipleFiles() throws Exception
    {
        MockMultipartFile first = new MockMultipartFile("files", "成绩单.xlsx", "application/octet-stream", FILE_CONTENT);
        MockMultipartFile second = new MockMultipartFile("files", "名单.xlsx", "application/octet-stream", FILE_CONTENT);

        AjaxResult result = controller.uploadFiles(java.util.List.of(first, second));

        assertEquals(200, result.get(AjaxResult.CODE_TAG));
        assertEquals(2, String.valueOf(result.get("urls")).split(",").length);
        assertEquals("成绩单.xlsx,名单.xlsx", result.get("originalFilenames"));
        assertEquals(2, uploadedFileCount());
    }

    @Test
    @DisplayName("多文件上传：文件列表为 null 时返回 error")
    void uploadMultipleFilesNull() throws Exception
    {
        AjaxResult result = controller.uploadFiles(null);

        assertNotEquals(200, result.get(AjaxResult.CODE_TAG));
    }

    @Test
    @DisplayName("本地资源下载：按 profile 前缀解析并写出内容；非法资源名放弃")
    void resourceDownload() throws Exception
    {
        Path upload = Files.createDirectories(tempDir.resolve("upload"));
        Files.write(upload.resolve("avatar.txt"), FILE_CONTENT);
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.resourceDownload("/profile/upload/avatar.txt", new MockHttpServletRequest(), response);
        assertArrayEquals(FILE_CONTENT, response.getContentAsByteArray());

        MockHttpServletResponse rejected = new MockHttpServletResponse();
        controller.resourceDownload("/profile/../../etc/passwd", new MockHttpServletRequest(), rejected);
        assertEquals(0, rejected.getContentAsByteArray().length);
    }

    private void admin(boolean isAdmin)
    {
        security.when(SecurityUtils::isAdmin).thenReturn(isAdmin);
    }

    /** 上传落在按日期分层的子目录里，这里递归统计真正的文件数 */
    private long uploadedFileCount() throws Exception
    {
        try (var paths = Files.walk(tempDir.resolve("upload")))
        {
            return paths.filter(Files::isRegularFile).count();
        }
    }
}
