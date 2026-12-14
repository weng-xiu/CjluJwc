package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

import com.yu.brm.domain.BrmClass;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.facade.BrmCollaborationFacade;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.SysTeacherLink;
import com.yu.system.domain.SysUserRole;
import com.yu.system.mapper.SysStudentMapper;
import com.yu.system.mapper.SysTeacherLinkMapper;
import com.yu.system.mapper.SysUserMapper;
import com.yu.system.mapper.SysUserRoleMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 账号同步服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>教师同步包含用户、教师关联、身份更新和角色分配四个写入动作，任何一步失败都必须
 * 只回滚当前教师并继续后续教师。学生同步当前为框架预留，本类钉住其班级校验契约。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class AccountSyncServiceImplTest
{
    @Mock
    private BrmCollaborationFacade brmTeacherService;

    @Mock
    private BrmCollaborationFacade brmClassService;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private SysTeacherLinkMapper teacherLinkMapper;

    @Mock
    private SysStudentMapper studentMapper;

    @Mock
    private SysUserRoleMapper userRoleMapper;

    @Mock
    private SysConfigServiceImpl configService;

    @Mock
    private PlatformTransactionManager transactionManager;

    private AccountSyncServiceImpl accountSyncService;

    @BeforeEach
    void setUp()
    {
        accountSyncService = new AccountSyncServiceImpl(transactionManager);
        ReflectionTestUtils.setField(accountSyncService, "brmTeacherService", brmTeacherService);
        ReflectionTestUtils.setField(accountSyncService, "brmClassService", brmClassService);
        ReflectionTestUtils.setField(accountSyncService, "userMapper", userMapper);
        ReflectionTestUtils.setField(accountSyncService, "teacherLinkMapper", teacherLinkMapper);
        ReflectionTestUtils.setField(accountSyncService, "studentMapper", studentMapper);
        ReflectionTestUtils.setField(accountSyncService, "userRoleMapper", userRoleMapper);
        ReflectionTestUtils.setField(accountSyncService, "configService", configService);
    }

    @Test
    @DisplayName("新建教师账号：四个写入动作完整，事务传播为 REQUIRES_NEW")
    void syncTeacherAccounts_createsUserAndRelationsInIndependentTransaction()
    {
        BrmTeacher teacher = teacher(1L, "T001");
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(List.of(teacher));
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("123456");
        doAnswer(invocation -> {
            invocation.<SysUser>getArgument(0).setUserId(100L);
            return 1;
        }).when(userMapper).insertUser(any());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("123456")).thenReturn("encoded");

            Map<String, Integer> result = accountSyncService.syncTeacherAccounts(null);

            assertEquals(1, result.get("created").intValue());
            assertEquals(0, result.get("skipped").intValue());
            assertEquals(0, result.get("failed").intValue());
        }

        ArgumentCaptor<BrmTeacher> queryCaptor = ArgumentCaptor.forClass(BrmTeacher.class);
        verify(brmTeacherService).selectBrmTeacherListWithoutScope(queryCaptor.capture());
        assertNull(queryCaptor.getValue().getDeptId());
        ArgumentCaptor<SysUser> userCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insertUser(userCaptor.capture());
        SysUser user = userCaptor.getValue();
        assertEquals("T001", user.getUserName());
        assertEquals("张老师", user.getNickName());
        assertEquals("teacher", user.getUserCategory());
        assertEquals("active", user.getAccountStatus());
        assertEquals("encoded", user.getPassword());
        assertEquals(10L, user.getDeptId());
        assertEquals("0", user.getStatus());
        assertEquals("1", user.getSex());
        assertEquals("13800000000", user.getPhonenumber());
        assertEquals("teacher@example.com", user.getEmail());

        ArgumentCaptor<SysTeacherLink> linkCaptor = ArgumentCaptor.forClass(SysTeacherLink.class);
        verify(teacherLinkMapper).insertTeacherLink(linkCaptor.capture());
        assertEquals(100L, linkCaptor.getValue().getUserId());
        assertEquals(1L, linkCaptor.getValue().getTeacherId());
        assertEquals("T001", linkCaptor.getValue().getTeacherCode());
        ArgumentCaptor<SysUser> updateCaptor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateUser(updateCaptor.capture());
        assertEquals(100L, updateCaptor.getValue().getUserId());
        assertEquals("teacher", updateCaptor.getValue().getUserCategory());
        assertEquals(1L, updateCaptor.getValue().getIdentityId());
        ArgumentCaptor<List<SysUserRole>> roleCaptor = ArgumentCaptor.forClass(List.class);
        verify(userRoleMapper).batchUserRole(roleCaptor.capture());
        assertEquals(100L, roleCaptor.getValue().get(0).getUserId());
        assertEquals(6L, roleCaptor.getValue().get(0).getRoleId());

        ArgumentCaptor<TransactionDefinition> txCaptor = ArgumentCaptor.forClass(TransactionDefinition.class);
        verify(transactionManager).getTransaction(txCaptor.capture());
        assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, txCaptor.getValue().getPropagationBehavior());
        verify(transactionManager).commit(any());
    }

    @Test
    @DisplayName("已有教师关联：跳过账号与角色写入")
    void syncTeacherAccounts_existingLinkIsSkipped()
    {
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(List.of(teacher(1L, "T001")));
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("123456");
        when(teacherLinkMapper.selectTeacherLinkByTeacherId(1L)).thenReturn(new SysTeacherLink());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("123456")).thenReturn("encoded");
            Map<String, Integer> result = accountSyncService.syncTeacherAccounts(null);
            assertEquals(0, result.get("created").intValue());
            assertEquals(1, result.get("skipped").intValue());
            assertEquals(0, result.get("failed").intValue());
        }

        verifyNoInteractions(userMapper, userRoleMapper);
        verify(transactionManager).commit(any());
    }

    @Test
    @DisplayName("已有同工号用户：复用用户 ID，不重复创建账号")
    void syncTeacherAccounts_reusesExistingUser()
    {
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(List.of(teacher(1L, "T001")));
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("123456");
        SysUser existing = new SysUser();
        existing.setUserId(50L);
        when(userMapper.selectUserByUserName("T001")).thenReturn(existing);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("123456")).thenReturn("encoded");
            Map<String, Integer> result = accountSyncService.syncTeacherAccounts(null);
            assertEquals(1, result.get("created").intValue());
        }

        verify(userMapper, never()).insertUser(any());
        ArgumentCaptor<SysTeacherLink> linkCaptor = ArgumentCaptor.forClass(SysTeacherLink.class);
        verify(teacherLinkMapper).insertTeacherLink(linkCaptor.capture());
        assertEquals(50L, linkCaptor.getValue().getUserId());
        ArgumentCaptor<List<SysUserRole>> roleCaptor = ArgumentCaptor.forClass(List.class);
        verify(userRoleMapper).batchUserRole(roleCaptor.capture());
        assertEquals(50L, roleCaptor.getValue().get(0).getUserId());
    }

    @Test
    @DisplayName("单教师失败：当前事务回滚，后续教师继续同步")
    void syncTeacherAccounts_failureRollsBackOnlyCurrentTeacher()
    {
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(List.of(
                teacher(1L, "T001"), teacher(2L, "T002")));
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("123456");
        doAnswer(invocation -> {
            SysUser user = invocation.getArgument(0);
            user.setUserId("T001".equals(user.getUserName()) ? 100L : 101L);
            return 1;
        }).when(userMapper).insertUser(any());
        when(userRoleMapper.batchUserRole(anyList()))
                .thenThrow(new IllegalStateException("role insert failed"))
                .thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("123456")).thenReturn("encoded");
            Map<String, Integer> result = accountSyncService.syncTeacherAccounts(null);
            assertEquals(1, result.get("created").intValue());
            assertEquals(0, result.get("skipped").intValue());
            assertEquals(1, result.get("failed").intValue());
        }

        verify(transactionManager, times(2)).getTransaction(any());
        verify(transactionManager, times(1)).rollback(any());
        verify(transactionManager, times(1)).commit(any());
        verify(userRoleMapper, times(2)).batchUserRole(anyList());
    }

    @Test
    @DisplayName("院系过滤与空列表：查询条件正确且不开启教师事务")
    void syncTeacherAccounts_deptFilterAndEmptyList()
    {
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(List.of());
        when(configService.selectConfigByKey("sys.user.initPassword")).thenReturn("123456");

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(() -> SecurityUtils.encryptPassword("123456")).thenReturn("encoded");
            Map<String, Integer> result = accountSyncService.syncTeacherAccounts(9L);
            assertEquals(0, result.get("created").intValue());
            assertEquals(0, result.get("skipped").intValue());
            assertEquals(0, result.get("failed").intValue());
        }

        ArgumentCaptor<BrmTeacher> queryCaptor = ArgumentCaptor.forClass(BrmTeacher.class);
        verify(brmTeacherService).selectBrmTeacherListWithoutScope(queryCaptor.capture());
        assertEquals(9L, queryCaptor.getValue().getDeptId());
        verifyNoInteractions(transactionManager, teacherLinkMapper, userMapper, userRoleMapper);
    }

    @Test
    @DisplayName("学生同步预留：未指定班级时返回全零统计")
    void syncStudentAccounts_withoutClassReturnsZeroStats()
    {
        Map<String, Integer> result = accountSyncService.syncStudentAccounts(null);

        assertEquals(0, result.get("created").intValue());
        assertEquals(0, result.get("skipped").intValue());
        assertEquals(0, result.get("failed").intValue());
        verifyNoInteractions(brmClassService, studentMapper, userMapper, userRoleMapper);
    }

    @Test
    @DisplayName("学生同步预留：班级存在时返回全零统计")
    void syncStudentAccounts_existingClassReturnsZeroStats()
    {
        BrmClass brmClass = new BrmClass();
        brmClass.setClassId(3L);
        brmClass.setClassName("软件2301");
        when(brmClassService.selectBrmClassByClassId(3L)).thenReturn(brmClass);

        Map<String, Integer> result = accountSyncService.syncStudentAccounts(3L);

        assertEquals(0, result.get("created").intValue());
        assertEquals(0, result.get("skipped").intValue());
        assertEquals(0, result.get("failed").intValue());
        verifyNoInteractions(studentMapper, userMapper, userRoleMapper);
    }

    @Test
    @DisplayName("学生同步预留：班级不存在时明确报错")
    void syncStudentAccounts_missingClassThrows()
    {
        assertThrows(ServiceException.class, () -> accountSyncService.syncStudentAccounts(404L));
        verifyNoInteractions(studentMapper, userMapper, userRoleMapper);
    }

    private static BrmTeacher teacher(Long id, String code)
    {
        BrmTeacher teacher = new BrmTeacher();
        teacher.setTeacherId(id);
        teacher.setTeacherCode(code);
        teacher.setTeacherName("张老师");
        teacher.setDeptId(10L);
        teacher.setGender("1");
        teacher.setPhone("13800000000");
        teacher.setEmail("teacher@example.com");
        return teacher;
    }
}
