package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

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

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmCourseLibrary;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;

/**
 * 课程库服务单元测试（G5 覆盖率爬坡 · V6.58）。
 *
 * <p>纯 Mockito 隔离课程库/开课 Mapper，覆盖编码唯一性、删除前开课校验与批量导入逐行报告。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmCourseLibraryServiceImplTest {

    private static final Long COURSE_ID = 101L;

    @Mock
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Mock
    private TpmCourseOfferingMapper tpmCourseOfferingMapper;

    @InjectMocks
    private TpmCourseLibraryServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmCourseLibraryMapper.insertTpmCourseLibrary(any())).thenReturn(1);
        when(tpmCourseLibraryMapper.updateTpmCourseLibrary(any())).thenReturn(1);
        when(tpmCourseLibraryMapper.deleteTpmCourseLibraryByCourseId(any())).thenReturn(1);
        when(tpmCourseLibraryMapper.deleteTpmCourseLibraryByCourseIds(any())).thenReturn(2);
    }

    private TpmCourseLibrary course() {
        TpmCourseLibrary course = new TpmCourseLibrary();
        course.setCourseId(COURSE_ID);
        course.setCourseCode("CS101");
        course.setCourseName("程序设计基础");
        course.setCredit(3.0);
        return course;
    }

    @Test
    @DisplayName("详情与列表查询直通 Mapper")
    void queries() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseId(COURSE_ID)).thenReturn(course());
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryList(any()))
                .thenReturn(Collections.singletonList(course()));

        assertEquals("CS101", service.selectTpmCourseLibraryByCourseId(COURSE_ID).getCourseCode());
        assertEquals(1, service.selectTpmCourseLibraryList(new TpmCourseLibrary()).size());
    }

    @Test
    @DisplayName("新增：编码未被占用时写创建时间落库")
    void insert() {
        TpmCourseLibrary course = course();
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);

        assertEquals(1, service.insertTpmCourseLibrary(course));

        assertNotNull(course.getCreateTime());
        verify(tpmCourseLibraryMapper).insertTpmCourseLibrary(course);
    }

    @Test
    @DisplayName("新增：编码重复拒绝")
    void insertDuplicate() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertTpmCourseLibrary(course()));
        assertTrue(ex.getMessage().contains("CS101"));
        verify(tpmCourseLibraryMapper, never()).insertTpmCourseLibrary(any());
    }

    @Test
    @DisplayName("修改：编码不存在或命中自身时放行，命中他人时拒绝")
    void update() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);
        TpmCourseLibrary noDuplicate = course();
        assertEquals(1, service.updateTpmCourseLibrary(noDuplicate));
        assertNotNull(noDuplicate.getUpdateTime());

        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());
        assertEquals(1, service.updateTpmCourseLibrary(course()));

        TpmCourseLibrary other = course();
        other.setCourseId(999L);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());
        assertThrows(ServiceException.class, () -> service.updateTpmCourseLibrary(other));
    }

    @Test
    @DisplayName("单条删除：存在开课计划时拒绝，无开课时落库")
    void deleteSingle() {
        TpmCourseOffering offering = new TpmCourseOffering();
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any()))
                .thenReturn(Collections.singletonList(offering));
        assertTrue(assertThrows(ServiceException.class,
                () -> service.deleteTpmCourseLibraryByCourseId(COURSE_ID))
                .getMessage().contains("开课计划"));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(null);
        assertEquals(1, service.deleteTpmCourseLibraryByCourseId(COURSE_ID));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(Collections.emptyList());
        assertEquals(1, service.deleteTpmCourseLibraryByCourseId(COURSE_ID));
    }

    @Test
    @DisplayName("批量删除：任一课程存在开课计划即整体拒绝，全部无开课时批量落库")
    void deleteBatch() {
        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(null);
        assertEquals(2, service.deleteTpmCourseLibraryByCourseIds(new Long[] { 1L, 2L }));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(any())).thenReturn(Collections.emptyList());
        assertEquals(2, service.deleteTpmCourseLibraryByCourseIds(new Long[] { 1L, 2L }));

        when(tpmCourseOfferingMapper.selectTpmCourseOfferingList(org.mockito.ArgumentMatchers.argThat(
                q -> Long.valueOf(2L).equals(q.getCourseId()))))
                .thenReturn(Collections.singletonList(new TpmCourseOffering()));
        assertThrows(ServiceException.class,
                () -> service.deleteTpmCourseLibraryByCourseIds(new Long[] { 1L, 2L }));
        verify(tpmCourseLibraryMapper, times(2)).deleteTpmCourseLibraryByCourseIds(any());
    }

    @Test
    @DisplayName("导入：空列表拒绝")
    void importEmpty() {
        assertThrows(ServiceException.class, () -> service.importCourse(null, "admin", false));
        assertThrows(ServiceException.class,
                () -> service.importCourse(Collections.emptyList(), "admin", false));
    }

    @Test
    @DisplayName("导入：全部新增成功并写创建人")
    void importAllSuccess() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS102")).thenReturn(null);
        TpmCourseLibrary second = course();
        second.setCourseCode("CS102");

        String message = service.importCourse(Arrays.asList(course(), second), "admin", false);

        assertTrue(message.contains("全部导入成功"));
        assertTrue(message.contains("共 2 条"));
        ArgumentCaptor<TpmCourseLibrary> captor = ArgumentCaptor.forClass(TpmCourseLibrary.class);
        verify(tpmCourseLibraryMapper, times(2)).insertTpmCourseLibrary(captor.capture());
        assertEquals("admin", captor.getAllValues().get(0).getCreateBy());
        assertNotNull(captor.getAllValues().get(0).getCreateTime());
    }

    @Test
    @DisplayName("导入：支持覆盖时更新已存在课程")
    void importUpdateExisting() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());

        String message = service.importCourse(Collections.singletonList(course()), "admin", true);

        assertTrue(message.contains("更新 1 条"));
        ArgumentCaptor<TpmCourseLibrary> captor = ArgumentCaptor.forClass(TpmCourseLibrary.class);
        verify(tpmCourseLibraryMapper).updateTpmCourseLibrary(captor.capture());
        assertEquals(COURSE_ID, captor.getValue().getCourseId());
        assertEquals("admin", captor.getValue().getUpdateBy());
        assertNotNull(captor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("导入：已存在且不支持覆盖时全部失败抛出")
    void importExistingWithoutUpdateSupport() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.importCourse(Collections.singletonList(course()), "admin", false));
        assertTrue(ex.getMessage().contains("已存在"));
    }

    @Test
    @DisplayName("导入：必填缺失与负学分逐行记录，失败行不影响成功行")
    void importValidationRows() {
        TpmCourseLibrary noCode = course();
        noCode.setCourseCode(" ");
        TpmCourseLibrary noName = course();
        noName.setCourseCode("CS102");
        noName.setCourseName("");
        TpmCourseLibrary negativeCredit = course();
        negativeCredit.setCourseCode("CS103");
        negativeCredit.setCredit(-1.0);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.importCourse(Arrays.asList(noCode, noName, negativeCredit), "admin", false));
        assertTrue(ex.getMessage().contains("课程编码不能为空"));
        assertTrue(ex.getMessage().contains("课程名称不能为空"));
        assertTrue(ex.getMessage().contains("学分不能为负数"));

        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);
        String partial = service.importCourse(Arrays.asList(course(), noCode), "admin", false);
        assertTrue(partial.contains("成功 1 条"));
        assertTrue(partial.contains("失败 1 条"));
    }

    @Test
    @DisplayName("导入：落库异常被捕获并计入失败行")
    void importInsertFails() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);
        when(tpmCourseLibraryMapper.insertTpmCourseLibrary(any()))
                .thenThrow(new RuntimeException("唯一键冲突"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.importCourse(Collections.singletonList(course()), "admin", false));
        assertTrue(ex.getMessage().contains("唯一键冲突"));
    }

    @Test
    @DisplayName("导入：覆盖更新成功但存在失败行时返回部分成功报告")
    void importUpdateAndFailurePartial() {
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(course());
        TpmCourseLibrary noCode = course();
        noCode.setCourseCode("");

        String message = service.importCourse(Arrays.asList(course(), noCode), "admin", true);

        assertTrue(message.contains("更新 1 条"));
        assertTrue(message.contains("失败 1 条"));
    }

    @Test
    @DisplayName("导入：学分留空视为合法并新增成功")
    void importNullCredit() {
        TpmCourseLibrary noCredit = course();
        noCredit.setCredit(null);
        when(tpmCourseLibraryMapper.selectTpmCourseLibraryByCourseCode("CS101")).thenReturn(null);

        String message = service.importCourse(Collections.singletonList(noCredit), "admin", false);

        assertTrue(message.contains("全部导入成功"));
    }
}
