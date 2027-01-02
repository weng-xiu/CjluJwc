package com.yu.web.controller.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.core.domain.entity.SysRole;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.system.domain.SysPost;
import com.yu.system.domain.SysStudent;
import com.yu.system.domain.SysDataClass;
import com.yu.system.domain.dto.UserPasswordChangeRequest;
import com.yu.common.utils.file.FileUploadUtils;
import com.yu.common.utils.file.FileUtils;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.framework.web.service.SysPermissionService;
import com.yu.framework.web.service.TokenService;
import com.yu.system.facade.SystemConfigFacade;
import com.yu.system.facade.SystemUserFacade;
import com.yu.web.controller.system.SysProfileController;
import com.yu.web.domain.dto.SysDataClassForm;
import com.yu.web.domain.dto.SysPostForm;
import com.yu.web.domain.dto.SysRoleForm;
import com.yu.web.domain.dto.SysStudentForm;

/**
 * 管理端控制器补充测试：数据分类/角色/学生/岗位导出与编辑分支、个人中心改密与头像。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class AdminControllerExtraTest
{
    @Mock
    private SystemConfigFacade dataClassService;
    @Mock
    private SystemUserFacade userService;
    @Mock
    private SystemUserFacade roleService;
    @Mock
    private SystemUserFacade studentService;
    @Mock
    private SystemUserFacade postService;
    @Mock
    private TokenService tokenService;
    @Mock
    private SysPermissionService permissionService;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    private LoginUser loginAdmin()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        user.setAvatar("/profile/old.png");
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(1L);
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, java.util.List.of()));
        return loginUser;
    }

    private SysDataClassController dataClassCtrl()
    {
        SysDataClassController c = new SysDataClassController();
        ReflectionTestUtils.setField(c, "dataClassService", dataClassService);
        return c;
    }

    private SysRoleController roleCtrl()
    {
        SysRoleController c = new SysRoleController();
        ReflectionTestUtils.setField(c, "roleService", roleService);
        ReflectionTestUtils.setField(c, "tokenService", tokenService);
        ReflectionTestUtils.setField(c, "permissionService", permissionService);
        ReflectionTestUtils.setField(c, "userService", userService);
        ReflectionTestUtils.setField(c, "deptService", userService);
        return c;
    }

    private SysStudentController studentCtrl()
    {
        SysStudentController c = new SysStudentController();
        ReflectionTestUtils.setField(c, "studentService", studentService);
        return c;
    }

    private SysPostController postCtrl()
    {
        SysPostController c = new SysPostController();
        ReflectionTestUtils.setField(c, "postService", postService);
        return c;
    }

    private SysProfileController profileCtrl()
    {
        SysProfileController c = new SysProfileController();
        ReflectionTestUtils.setField(c, "userService", userService);
        ReflectionTestUtils.setField(c, "tokenService", tokenService);
        return c;
    }

    @Test
    @DisplayName("数据分类/角色/学生/岗位控制器：export 端点构造 ExcelUtil")
    void exportsUseExcelUtil()
    {
        when(dataClassService.selectDataClassList(any(SysDataClass.class))).thenReturn(new ArrayList<>());
        when(roleService.selectRoleList(any(SysRole.class))).thenReturn(new ArrayList<>());
        when(studentService.selectStudentList(any(SysStudent.class))).thenReturn(new ArrayList<>());
        when(postService.selectPostList(any(SysPost.class))).thenReturn(new ArrayList<>());
        MockHttpServletResponse resp = new MockHttpServletResponse();

        try (MockedConstruction<ExcelUtil> mc = mockConstruction(ExcelUtil.class))
        {
            dataClassCtrl().export(resp, new SysDataClass());
            roleCtrl().export(resp, new SysRole());
            studentCtrl().export(resp, new SysStudent());
            postCtrl().export(resp, new SysPost());
            assertEquals(4, mc.constructed().size());
        }
    }

    @Test
    @DisplayName("数据分类/角色/学生/岗位编辑：唯一性校验与更新分支")
    void editBranches()
    {
        loginAdmin();

        SysDataClassForm dc = new SysDataClassForm();
        dc.setTableName("sys_user");
        dc.setColumnName("user_name");
        when(dataClassService.checkColumnUnique(any(SysDataClass.class))).thenReturn(false);
        AjaxResult dup = dataClassCtrl().edit(dc);
        assertFalse(dup.isSuccess());
        assertTrue(String.valueOf(dup.get(AjaxResult.MSG_TAG)).contains("该表字段已登记"));
        when(dataClassService.checkColumnUnique(any(SysDataClass.class))).thenReturn(true);
        when(dataClassService.updateDataClass(any(SysDataClass.class))).thenReturn(1);
        assertTrue(dataClassCtrl().edit(dc).isSuccess());
        ArgumentCaptor<SysDataClass> dcCaptor = ArgumentCaptor.forClass(SysDataClass.class);
        verify(dataClassService, org.mockito.Mockito.atLeastOnce()).updateDataClass(dcCaptor.capture());
        assertEquals("admin", dcCaptor.getValue().getUpdateBy());
        assertEquals("sys_user", dcCaptor.getValue().getTableName());

        SysRoleForm role = new SysRoleForm();
        role.setRoleId(2L);
        role.setRoleName("教师");
        when(roleService.checkRoleNameUnique(any(SysRole.class))).thenReturn(false);
        assertFalse(roleCtrl().edit(role).isSuccess());
        when(roleService.checkRoleNameUnique(any(SysRole.class))).thenReturn(true);
        when(roleService.checkRoleKeyUnique(any(SysRole.class))).thenReturn(false);
        assertFalse(roleCtrl().edit(role).isSuccess());
        when(roleService.checkRoleKeyUnique(any(SysRole.class))).thenReturn(true);
        when(roleService.updateRole(any(SysRole.class))).thenReturn(1);
        assertTrue(roleCtrl().edit(role).isSuccess());
        verify(tokenService).refreshPermissionByRoleId(eq(2L), eq(permissionService));

        SysPostForm post = new SysPostForm();
        post.setPostName("教务岗");
        when(postService.checkPostNameUnique(any(SysPost.class))).thenReturn(false);
        assertFalse(postCtrl().edit(post).isSuccess());
        when(postService.checkPostNameUnique(any(SysPost.class))).thenReturn(true);
        when(postService.checkPostCodeUnique(any(SysPost.class))).thenReturn(false);
        assertFalse(postCtrl().edit(post).isSuccess());
        when(postService.checkPostCodeUnique(any(SysPost.class))).thenReturn(true);
        when(postService.updatePost(any(SysPost.class))).thenReturn(1);
        assertTrue(postCtrl().edit(post).isSuccess());

        SysStudentForm student = new SysStudentForm();
        when(studentService.updateStudent(any(SysStudent.class))).thenReturn(1);
        assertTrue(studentCtrl().edit(student).isSuccess());
        ArgumentCaptor<SysStudent> studentCaptor = ArgumentCaptor.forClass(SysStudent.class);
        verify(studentService).updateStudent(studentCaptor.capture());
        assertEquals("admin", studentCaptor.getValue().getUpdateBy());
    }

    @Test
    @DisplayName("个人中心改密：旧密码错误/新旧相同/更新失败/成功更新缓存")
    void updatePwdBranches()
    {
        LoginUser loginUser = loginAdmin();
        SysUser dbUser = new SysUser();
        dbUser.setUserId(1L);
        dbUser.setPassword("enc-old");
        when(userService.selectUserById(1L)).thenReturn(dbUser);
        UserPasswordChangeRequest request = new UserPasswordChangeRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");
        SysProfileController ctrl = profileCtrl();

        try (MockedStatic<SecurityUtils> sec = mockStatic(SecurityUtils.class))
        {
            sec.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
            sec.when(() -> SecurityUtils.matchesPassword("old", "enc-old")).thenReturn(false);
            when(userService.selectUserById(1L)).thenReturn(null);
            assertFalse(ctrl.updatePwd(request).isSuccess(), "用户被删后应提示重新登录而不是 NPE");

            when(userService.selectUserById(1L)).thenReturn(dbUser);
            assertFalse(ctrl.updatePwd(request).isSuccess());

            sec.when(() -> SecurityUtils.matchesPassword("old", "enc-old")).thenReturn(true);
            sec.when(() -> SecurityUtils.matchesPassword("new", "enc-old")).thenReturn(true);
            assertFalse(ctrl.updatePwd(request).isSuccess());

            sec.when(() -> SecurityUtils.matchesPassword("new", "enc-old")).thenReturn(false);
            sec.when(() -> SecurityUtils.encryptPassword(anyString())).thenReturn("enc-new");
            when(userService.resetUserPwd(1L, "enc-new")).thenReturn(0);
            assertFalse(ctrl.updatePwd(request).isSuccess());

            when(userService.resetUserPwd(1L, "enc-new")).thenReturn(1);
            assertTrue(ctrl.updatePwd(request).isSuccess());
            assertEquals("enc-new", loginUser.getUser().getPassword());
            verify(tokenService).setLoginUser(loginUser);
        }
    }

    @Test
    @DisplayName("头像上传：空文件/失败/成功替换旧头像并更新缓存")
    void avatarBranches() throws Exception
    {
        LoginUser loginUser = loginAdmin();
        SysProfileController ctrl = profileCtrl();

        MultipartFile empty = mock(MultipartFile.class);
        when(empty.isEmpty()).thenReturn(true);
        assertFalse(ctrl.avatar(empty).isSuccess());

        MultipartFile file = mock(MultipartFile.class);
        when(file.isEmpty()).thenReturn(false);
        try (MockedStatic<FileUploadUtils> upload = mockStatic(FileUploadUtils.class);
                MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class);
                MockedStatic<FileUtils> fileUtils = mockStatic(FileUtils.class))
        {
            config.when(RuoYiConfig::getAvatarPath).thenReturn("/tmp/avatar");
            config.when(RuoYiConfig::getProfile).thenReturn("/tmp/profile");
            upload.when(() -> FileUploadUtils.upload(eq("/tmp/avatar"), eq(file),
                    any(String[].class), eq(true))).thenReturn("/profile/new.png");
            fileUtils.when(() -> FileUtils.stripPrefix(anyString())).thenReturn("/old.png");

            when(userService.updateUserAvatar(1L, "/profile/new.png")).thenReturn(false);
            assertFalse(ctrl.avatar(file).isSuccess());

            when(userService.updateUserAvatar(1L, "/profile/new.png")).thenReturn(true);
            AjaxResult ok = ctrl.avatar(file);
            assertTrue(ok.isSuccess());
            assertEquals("/profile/new.png", ok.get("imgUrl"));
            assertEquals("/profile/new.png", loginUser.getUser().getAvatar());
            fileUtils.verify(() -> FileUtils.deleteFile("/tmp/profile/old.png"));
            verify(tokenService).setLoginUser(loginUser);
        }
    }
}
