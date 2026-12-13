package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCreditStructure;
import com.yu.tpm.domain.TpmTrainingPlan;
import com.yu.tpm.domain.dto.PlanImportRow;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCreditStructureMapper;
import com.yu.tpm.mapper.TpmTrainingPlanMapper;
import com.yu.tpm.service.impl.TpmCourseLibraryServiceImpl;
import com.yu.tpm.service.impl.TpmCreditStructureServiceImpl;
import com.yu.tpm.service.impl.TpmPlanSnapshotServiceImpl;

/**
 * 人才培养方案服务单元测试（G5 覆盖率爬坡 · V6.60）。
 *
 * <p>纯 Mockito 隔离方案/课程/学分结构 Mapper 与子表服务，覆盖发布锁定、
 * 版本递推复制、发布快照降级、级联删除校验与 Excel 导入逐行报告。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTrainingPlanServiceImplTest {

    private static final Long PLAN_ID = 201L;
    private static final Long NEW_PLAN_ID = 999L;
    private static final Long MAJOR_ID = 5L;

    @Mock
    private TpmTrainingPlanMapper tpmTrainingPlanMapper;

    @Mock
    private TpmCreditStructureMapper tpmCreditStructureMapper;

    @Mock
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Mock
    private TpmCourseLibraryServiceImpl tpmCourseLibraryService;

    @Mock
    private TpmCreditStructureServiceImpl tpmCreditStructureService;

    @Mock
    private TpmPlanSnapshotServiceImpl tpmPlanSnapshotService;

    @InjectMocks
    private TpmTrainingPlanServiceImpl service;

    @BeforeEach
    void setUp() {
        SysUser admin = new SysUser();
        admin.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(admin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, Collections.emptyList()));

        when(tpmTrainingPlanMapper.insertTpmTrainingPlan(any())).thenAnswer(invocation -> {
            TpmTrainingPlan plan = invocation.getArgument(0);
            if (plan != null) {
                plan.setPlanId(NEW_PLAN_ID);
            }
            return 1;
        });
        when(tpmTrainingPlanMapper.updateTpmTrainingPlan(any())).thenReturn(1);
        when(tpmTrainingPlanMapper.deleteTpmTrainingPlanByPlanId(any())).thenReturn(1);
        when(tpmTrainingPlanMapper.deleteTpmTrainingPlanByPlanIds(any())).thenReturn(2);
        when(tpmCreditStructureMapper.selectTpmCreditStructureList(any())).thenReturn(Collections.emptyList());
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryList(any())).thenReturn(Collections.emptyList());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private TpmTrainingPlan plan(String version, String publishStatus) {
        TpmTrainingPlan plan = new TpmTrainingPlan();
        plan.setPlanId(PLAN_ID);
        plan.setPlanName("计算机培养方案");
        plan.setMajorId(MAJOR_ID);
        plan.setPlanYear("2026");
        plan.setVersion(version);
        plan.setPublishStatus(publishStatus);
        return plan;
    }

    private PlanImportRow importRow(String planName, String majorCode, String year, String education, String codes) {
        PlanImportRow row = new PlanImportRow();
        row.setPlanName(planName);
        row.setMajorCode(majorCode);
        row.setPlanYear(year);
        row.setEducationLevel(education);
        row.setCourseCodes(codes);
        row.setTotalCredits(160.0);
        return row;
    }

    @Test
    @DisplayName("详情与列表查询直通 Mapper")
    void queries() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "0"));
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanList(any()))
                .thenReturn(Collections.singletonList(plan("V1", "0")));

        assertEquals(PLAN_ID, service.selectTpmTrainingPlanByPlanId(PLAN_ID).getPlanId());
        assertEquals(1, service.selectTpmTrainingPlanList(new TpmTrainingPlan()).size());
    }

    @Test
    @DisplayName("新增：版本号为空默认 V1 并写创建时间")
    void insertDefaults() {
        TpmTrainingPlan blank = plan(null, "0");
        assertEquals(1, service.insertTpmTrainingPlan(blank));
        assertEquals("V1", blank.getVersion());
        assertNotNull(blank.getCreateTime());

        TpmTrainingPlan explicit = plan("V2", "0");
        service.insertTpmTrainingPlan(explicit);
        assertEquals("V2", explicit.getVersion());
    }

    @Test
    @DisplayName("修改：未传主键不校验发布状态，传主键时按库中状态校验")
    void update() {
        TpmTrainingPlan noId = plan("V1", "0");
        noId.setPlanId(null);
        assertEquals(1, service.updateTpmTrainingPlan(noId));
        assertNotNull(noId.getUpdateTime());
        verify(tpmTrainingPlanMapper, never()).selectTpmTrainingPlanByPlanId(any());

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.updateTpmTrainingPlan(plan("V1", "0")));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "1"));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.updateTpmTrainingPlan(plan("V1", "1"))).getMessage().contains("已发布"));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "0"));
        assertEquals(1, service.updateTpmTrainingPlan(plan("V1", "0")));
    }

    @Test
    @DisplayName("删除：已发布、存在学分结构或课程时均拒绝，否则落库")
    void deleteChecks() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "1"));
        assertThrows(ServiceException.class, () -> service.deleteTpmTrainingPlanByPlanId(PLAN_ID));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "0"));
        when(tpmCreditStructureMapper.selectTpmCreditStructureList(any()))
                .thenReturn(Collections.singletonList(new TpmCreditStructure()));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.deleteTpmTrainingPlanByPlanId(PLAN_ID)).getMessage().contains("学分结构"));

        when(tpmCreditStructureMapper.selectTpmCreditStructureList(any())).thenReturn(null);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryList(any()))
                .thenReturn(Collections.singletonList(new TpmCourseLibrary()));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.deleteTpmTrainingPlanByPlanId(PLAN_ID)).getMessage().contains("课程"));

        when(tpmCourseLibraryMapper.selectTpmCourseLibraryList(any())).thenReturn(null);
        assertEquals(1, service.deleteTpmTrainingPlanByPlanId(PLAN_ID));
    }

    @Test
    @DisplayName("批量删除：任一方案不可删即拒绝，全部可删时批量落库")
    void deleteBatch() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(any())).thenReturn(plan("V1", "0"));
        assertEquals(2, service.deleteTpmTrainingPlanByPlanIds(new Long[] { 1L, 2L }));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(2L)).thenReturn(plan("V1", "1"));
        assertThrows(ServiceException.class,
                () -> service.deleteTpmTrainingPlanByPlanIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("发布：不存在或重复发布拒绝")
    void publishValidation() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.publishTrainingPlan(PLAN_ID));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "1"));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.publishTrainingPlan(PLAN_ID)).getMessage().contains("重复发布"));
    }

    @Test
    @DisplayName("发布：同专业同学年已有发布方案时拒绝，专业为空时跳过冲突校验")
    void publishConflict() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "0"));
        when(tpmTrainingPlanMapper.countPublishedConflict(MAJOR_ID, "2026", PLAN_ID)).thenReturn(1);
        assertTrue(assertThrows(ServiceException.class,
                () -> service.publishTrainingPlan(PLAN_ID)).getMessage().contains("已存在其他已发布方案"));

        TpmTrainingPlan noMajor = plan("V1", "0");
        noMajor.setMajorId(null);
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(noMajor);
        assertEquals(1, service.publishTrainingPlan(PLAN_ID));
        verify(tpmTrainingPlanMapper, times(1)).countPublishedConflict(any(), anyString(), any());
    }

    @Test
    @DisplayName("发布：补齐版本号、写发布时间并生成快照")
    void publishSuccess() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan(null, "0"));
        when(tpmTrainingPlanMapper.countPublishedConflict(MAJOR_ID, "2026", PLAN_ID)).thenReturn(0);

        assertEquals(1, service.publishTrainingPlan(PLAN_ID));

        ArgumentCaptor<TpmTrainingPlan> captor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).updateTpmTrainingPlan(captor.capture());
        assertEquals("1", captor.getValue().getPublishStatus());
        assertEquals("V1", captor.getValue().getVersion());
        assertNotNull(captor.getValue().getPublishDate());

        ArgumentCaptor<TpmTrainingPlan> snapshot = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmPlanSnapshotService).createSnapshotOnPublish(snapshot.capture());
        assertEquals("V1", snapshot.getValue().getVersion());
    }

    @Test
    @DisplayName("发布：快照失败不影响发布结果，更新 0 行时不生成快照")
    void publishSnapshotFailure() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V2", "0"));
        when(tpmTrainingPlanMapper.countPublishedConflict(MAJOR_ID, "2026", PLAN_ID)).thenReturn(0);
        org.mockito.Mockito.doThrow(new RuntimeException("快照失败"))
                .when(tpmPlanSnapshotService).createSnapshotOnPublish(any());

        assertEquals(1, service.publishTrainingPlan(PLAN_ID));

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V2", "0"));
        when(tpmTrainingPlanMapper.updateTpmTrainingPlan(any())).thenReturn(0);
        assertEquals(0, service.publishTrainingPlan(PLAN_ID));
    }

    @Test
    @DisplayName("废止：置为已废止并刷新更新时间")
    void deprecate() {
        assertEquals(1, service.deprecateTrainingPlan(PLAN_ID));

        ArgumentCaptor<TpmTrainingPlan> captor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).updateTpmTrainingPlan(captor.capture());
        assertEquals("2", captor.getValue().getPublishStatus());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("复制：源方案不存在拒绝")
    void copyNotFound() {
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.copyTrainingPlan(PLAN_ID));
    }

    @Test
    @DisplayName("复制：版本按同专业同年最大版本递增，课程编码替换版本后缀")
    void copySuccess() {
        TpmTrainingPlan src = plan("V1", "1");
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(src);
        TpmTrainingPlan sibling = plan("V3", "0");
        TpmTrainingPlan invalid = plan("abc", "0");
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanList(any()))
                .thenReturn(Arrays.asList(plan("V1", "0"), sibling, invalid));

        TpmCourseLibrary withSuffix = new TpmCourseLibrary();
        withSuffix.setCourseCode("MATH101-V2");
        TpmCourseLibrary noCode = new TpmCourseLibrary();
        noCode.setCourseCode(" ");
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryList(any()))
                .thenReturn(Arrays.asList(withSuffix, noCode));
        TpmCreditStructure struct = new TpmCreditStructure();
        struct.setStructId(7L);
        when(tpmCreditStructureMapper.selectTpmCreditStructureList(any()))
                .thenReturn(Collections.singletonList(struct));

        assertEquals(NEW_PLAN_ID, service.copyTrainingPlan(PLAN_ID));

        ArgumentCaptor<TpmTrainingPlan> planCaptor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).insertTpmTrainingPlan(planCaptor.capture());
        assertEquals("V4", planCaptor.getValue().getVersion());
        assertEquals("0", planCaptor.getValue().getPublishStatus());
        assertEquals("admin", planCaptor.getValue().getCreateBy());

        ArgumentCaptor<TpmCourseLibrary> courseCaptor = ArgumentCaptor.forClass(TpmCourseLibrary.class);
        verify(tpmCourseLibraryService, times(2)).insertTpmCourseLibrary(courseCaptor.capture());
        assertEquals("MATH101-V4", courseCaptor.getAllValues().get(0).getCourseCode());
        assertEquals(NEW_PLAN_ID, courseCaptor.getAllValues().get(0).getPlanId());
        assertNull(courseCaptor.getAllValues().get(0).getCourseId());
        assertEquals(" ", courseCaptor.getAllValues().get(1).getCourseCode());

        ArgumentCaptor<TpmCreditStructure> structCaptor = ArgumentCaptor.forClass(TpmCreditStructure.class);
        verify(tpmCreditStructureService).insertTpmCreditStructure(structCaptor.capture());
        assertNull(structCaptor.getValue().getStructId());
        assertEquals(NEW_PLAN_ID, structCaptor.getValue().getPlanId());
    }

    @Test
    @DisplayName("复制：无专业或无登录上下文时版本回退 V1、操作人回退 system")
    void copyWithoutMajorAndLogin() {
        SecurityContextHolder.clearContext();
        TpmTrainingPlan src = plan(null, "0");
        src.setMajorId(null);
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(src);

        assertEquals(NEW_PLAN_ID, service.copyTrainingPlan(PLAN_ID));

        ArgumentCaptor<TpmTrainingPlan> captor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).insertTpmTrainingPlan(captor.capture());
        assertEquals("V1", captor.getValue().getVersion());
        assertEquals("system", captor.getValue().getCreateBy());
        verify(tpmTrainingPlanMapper, never()).selectTpmTrainingPlanList(any());
    }

    @Test
    @DisplayName("保存方案及子表：新增与修改分支、状态默认值与空子表")
    void savePlanWithChildren() {
        TpmTrainingPlan insertPlan = plan(null, "0");
        insertPlan.setPlanId(null);
        TpmCourseLibrary newCourse = new TpmCourseLibrary();
        TpmCourseLibrary existCourse = new TpmCourseLibrary();
        existCourse.setCourseId(3L);
        existCourse.setStatus("1");
        TpmCreditStructure newCredit = new TpmCreditStructure();
        TpmCreditStructure existCredit = new TpmCreditStructure();
        existCredit.setStructId(4L);
        existCredit.setStatus("1");

        assertEquals(1, service.savePlanWithChildren(insertPlan,
                Arrays.asList(newCourse, existCourse), Arrays.asList(newCredit, existCredit)));

        assertEquals(NEW_PLAN_ID, newCourse.getPlanId());
        assertEquals("0", newCourse.getStatus());
        assertEquals("1", existCourse.getStatus());
        verify(tpmCourseLibraryService).insertTpmCourseLibrary(newCourse);
        verify(tpmCourseLibraryService).updateTpmCourseLibrary(existCourse);
        verify(tpmCreditStructureService).insertTpmCreditStructure(newCredit);
        verify(tpmCreditStructureService).updateTpmCreditStructure(existCredit);

        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(plan("V1", "0"));
        assertEquals(1, service.savePlanWithChildren(plan("V1", "0"), null, null));
    }

    @Test
    @DisplayName("导入：空数据拒绝")
    void importEmpty() {
        assertThrows(ServiceException.class, () -> service.importPlan(null, "admin", false));
        assertThrows(ServiceException.class,
                () -> service.importPlan(Collections.emptyList(), "admin", false));
    }

    @Test
    @DisplayName("导入：必填缺失、专业不存在、文件内业务键重复均逐行记录")
    void importValidation() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectMajorIdByCode("NO")).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.importPlan(Arrays.asList(
                importRow(" ", "CS", "2026", "本科", null),
                importRow("方案A", "NO", "2026", "本科", null),
                importRow("方案B", "CS", "2026", "本科", null),
                importRow("方案C", "CS", "2026", "本科", null)), "admin", false));
        assertTrue(ex.getMessage().contains("均不能为空"));
        assertTrue(ex.getMessage().contains("不存在"));
        assertTrue(ex.getMessage().contains("相同业务键"));
    }

    @Test
    @DisplayName("导入：课程编码不存在时整行跳过")
    void importCourseMissing() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode(anyString())).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", "CS101")), "admin", false));
        assertTrue(ex.getMessage().contains("在课程库中不存在"));
    }

    @Test
    @DisplayName("导入：新建草稿并挂接课程，版本缺省 V1")
    void importNewPlan() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(null);
        TpmCourseLibrary course1 = new TpmCourseLibrary();
        course1.setCourseId(11L);
        TpmCourseLibrary course2 = new TpmCourseLibrary();
        course2.setCourseId(12L);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course1);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS102")).thenReturn(course2);

        String message = service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", "CS101,CS102")), "admin", false);

        assertTrue(message.contains("全部导入成功"));
        assertTrue(message.contains("1 条新增"));
        ArgumentCaptor<TpmTrainingPlan> captor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).insertTpmTrainingPlan(captor.capture());
        assertEquals("V1", captor.getValue().getVersion());
        assertEquals("1", captor.getValue().getEducationLevel());
        assertEquals("admin", captor.getValue().getCreateBy());
        verify(tpmCourseLibraryMapper, times(2)).updateTpmCourseLibrary(any());
    }

    @Test
    @DisplayName("导入：更新支持覆盖未发布方案，已发布方案拒绝覆盖")
    void importUpdateSupport() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        TpmTrainingPlan existing = plan("V1", "0");
        existing.setPlanId(PLAN_ID);
        existing.setPlanName("方案A");
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(existing);

        String message = service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", null)), "admin", true);
        assertTrue(message.contains("覆盖更新"));
        verify(tpmTrainingPlanMapper).updateTpmTrainingPlan(any());

        TpmTrainingPlan published = plan("V1", "1");
        published.setPlanName("方案A");
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(published);
        ServiceException ex = assertThrows(ServiceException.class, () -> service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", null)), "admin", true));
        assertTrue(ex.getMessage().contains("已发布，不允许覆盖导入"));
    }

    @Test
    @DisplayName("导入：方案已存在且未勾选更新支持时失败")
    void importExistingWithoutSupport() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(plan("V1", "0"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", null)), "admin", false));
        assertTrue(ex.getMessage().contains("如需覆盖请勾选更新支持"));
    }

    @Test
    @DisplayName("导入：落库异常被捕获并计入失败行")
    void importExceptionCaught() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1"))
                .thenThrow(new RuntimeException("数据库异常"));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", null)), "admin", false));
        assertTrue(ex.getMessage().contains("数据库异常"));
    }

    @Test
    @DisplayName("导入：新增与覆盖更新混合成功时报告两类数量")
    void importMixedSuccess() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(null);
        TpmTrainingPlan existing = plan("V1", "0");
        existing.setPlanId(PLAN_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2027", "1")).thenReturn(existing);

        String message = service.importPlan(Arrays.asList(
                importRow("方案A", "CS", "2026", "本科", null),
                importRow("方案B", "CS", "2027", "本科", null)), "admin", true);

        assertTrue(message.contains("1 条新增"));
        assertTrue(message.contains("1 条覆盖更新"));
    }

    @Test
    @DisplayName("导入：学历层次标签归一为编码，未知与空值原样保留")
    void importEducationNormalization() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(any(), anyString(), any())).thenReturn(null);
        List<TpmTrainingPlan> inserted = new ArrayList<>();
        when(tpmTrainingPlanMapper.insertTpmTrainingPlan(any())).thenAnswer(invocation -> {
            TpmTrainingPlan plan = invocation.getArgument(0);
            if (plan != null) {
                plan.setPlanId((long) (inserted.size() + 1));
                inserted.add(plan);
            }
            return 1;
        });

        service.importPlan(Arrays.asList(
                importRow("本科方案", "CS", "2026", "本科", null),
                importRow("专科方案", "CS", "2026", "专科", null),
                importRow("硕士方案", "CS", "2026", "硕士研究生", null),
                importRow("博士方案", "CS", "2026", "博士研究生", null),
                importRow("未知方案", "CS", "2026", "其他", null),
                importRow("空学历方案", "CS", "2026", " ", null)), "admin", false);

        assertEquals("1", inserted.get(0).getEducationLevel());
        assertEquals("2", inserted.get(1).getEducationLevel());
        assertEquals("3", inserted.get(2).getEducationLevel());
        assertEquals("4", inserted.get(3).getEducationLevel());
        assertEquals("其他", inserted.get(4).getEducationLevel());
        assertNull(inserted.get(5).getEducationLevel());
    }

    @Test
    @DisplayName("复制：同专业无兄弟方案时按源版本递增")
    void copyWithoutSiblings() {
        TpmTrainingPlan src = plan("V2", "1");
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanByPlanId(PLAN_ID)).thenReturn(src);
        when(tpmTrainingPlanMapper.selectTpmTrainingPlanList(any())).thenReturn(null);

        assertEquals(NEW_PLAN_ID, service.copyTrainingPlan(PLAN_ID));

        ArgumentCaptor<TpmTrainingPlan> captor = ArgumentCaptor.forClass(TpmTrainingPlan.class);
        verify(tpmTrainingPlanMapper).insertTpmTrainingPlan(captor.capture());
        assertEquals("V3", captor.getValue().getVersion());
    }

    @Test
    @DisplayName("导入：硕士/博士简称同样归一为编码")
    void importEducationAlias() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(any(), anyString(), any())).thenReturn(null);
        List<TpmTrainingPlan> inserted = new ArrayList<>();
        when(tpmTrainingPlanMapper.insertTpmTrainingPlan(any())).thenAnswer(invocation -> {
            TpmTrainingPlan plan = invocation.getArgument(0);
            if (plan != null) {
                plan.setPlanId((long) (inserted.size() + 1));
                inserted.add(plan);
            }
            return 1;
        });

        service.importPlan(Arrays.asList(
                importRow("硕士简称", "CS", "2026", "硕士", null),
                importRow("博士简称", "CS", "2026", "博士", null)), "admin", false);

        assertEquals("3", inserted.get(0).getEducationLevel());
        assertEquals("4", inserted.get(1).getEducationLevel());
    }

    @Test
    @DisplayName("导入：课程已挂在目标方案下时不重复更新")
    void importSkipsAlreadyBoundCourse() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(null);
        TpmCourseLibrary bound = new TpmCourseLibrary();
        bound.setCourseId(11L);
        bound.setPlanId(NEW_PLAN_ID);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(bound);

        service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", "CS101")), "admin", false);

        verify(tpmCourseLibraryMapper, never()).updateTpmCourseLibrary(any());
    }

    @Test
    @DisplayName("导入：课程编码支持中英文分隔符并去重")
    void importCourseSeparators() {
        when(tpmTrainingPlanMapper.selectMajorIdByCode("CS")).thenReturn(MAJOR_ID);
        when(tpmTrainingPlanMapper.selectPlanByBizKey(MAJOR_ID, "2026", "1")).thenReturn(null);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(new TpmCourseLibrary());
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS102")).thenReturn(new TpmCourseLibrary());

        String message = service.importPlan(
                Collections.singletonList(importRow("方案A", "CS", "2026", "本科", "CS101；CS102、CS101")), "admin", false);

        assertTrue(message.contains("导入成功"));
        verify(tpmCourseLibraryMapper, times(2)).selectTpmCourseLibraryByCourseCode(anyString());
    }
}
