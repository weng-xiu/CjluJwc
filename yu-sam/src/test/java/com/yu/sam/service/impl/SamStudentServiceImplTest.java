package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamCertificate;
import com.yu.sam.domain.SamStatusChange;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamStudentImportResult;
import com.yu.sam.mapper.SamCertificateMapper;
import com.yu.sam.mapper.SamStatusChangeMapper;
import com.yu.sam.mapper.SamStudentMapper;
import com.yu.sam.service.SamStudentImportProgressListener;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 学籍服务 CRUD 守卫、级联删除校验与导入逐行校验分支测试。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamStudentServiceImplTest
{
    @Mock
    private SamStudentMapper samStudentMapper;

    @Mock
    private SamStatusChangeMapper samStatusChangeMapper;

    @Mock
    private SamCertificateMapper samCertificateMapper;

    @Mock
    private SystemCollaborationFacade dataChangeAuditService;

    @InjectMocks
    private SamStudentServiceImpl service;

    private SamStudent student(String studentNo, String studentName)
    {
        SamStudent student = new SamStudent();
        student.setStudentNo(studentNo);
        student.setStudentName(studentName);
        student.setMajorId(11L);
        student.setDeptId(12L);
        student.setClassId(13L);
        return student;
    }

    @Test
    @DisplayName("查询委托：按学生ID、用户ID与条件列表透传")
    void selectDelegates()
    {
        SamStudent s = student("S1", "张三");
        when(samStudentMapper.selectSamStudentByStudentId(1L)).thenReturn(s);
        when(samStudentMapper.selectSamStudentByUserId(2L)).thenReturn(s);
        when(samStudentMapper.selectSamStudentList(s)).thenReturn(List.of(s));

        assertEquals(s, service.selectSamStudentByStudentId(1L));
        assertEquals(s, service.selectSamStudentByUserId(2L));
        assertEquals(1, service.selectSamStudentList(s).size());
    }

    @Test
    @DisplayName("新增学籍：学号重复抛业务异常，不落库")
    void insert_rejectsDuplicateStudentNo()
    {
        SamStudent input = student("DUP", "张三");
        when(samStudentMapper.selectSamStudentList(any(SamStudent.class)))
                .thenReturn(List.of(student("DUP", "已有")));

        ServiceException e = assertThrows(ServiceException.class, () -> service.insertSamStudent(input));

        assertTrue(e.getMessage().contains("学号'DUP'已存在"));
        verify(samStudentMapper, never()).insertSamStudent(any());
    }

    @Test
    @DisplayName("新增学籍：无重复时补创建时间并落库")
    void insert_successSetsCreateTime()
    {
        SamStudent input = student("S2", "李四");
        when(samStudentMapper.selectSamStudentList(any(SamStudent.class))).thenReturn(null);
        when(samStudentMapper.insertSamStudent(input)).thenReturn(1);

        assertEquals(1, service.insertSamStudent(input));
        assertNotNull(input.getCreateTime());
    }

    @Test
    @DisplayName("修改学籍：已毕业学生拒绝修改")
    void update_rejectsGraduatedStudent()
    {
        SamStudent existing = student("S3", "王五");
        existing.setStudentId(3L);
        existing.setStudentStatus("3");
        when(samStudentMapper.selectSamStudentByStudentId(3L)).thenReturn(existing);

        SamStudent upd = new SamStudent();
        upd.setStudentId(3L);
        ServiceException e = assertThrows(ServiceException.class, () -> service.updateSamStudent(upd));

        assertTrue(e.getMessage().contains("已毕业的学生不允许修改学籍信息"));
        verify(samStudentMapper, never()).updateSamStudent(any());
    }

    @Test
    @DisplayName("修改学籍：库中无原记录时不写变更流水")
    void update_nullExistingSkipsAudit()
    {
        when(samStudentMapper.selectSamStudentByStudentId(4L)).thenReturn(null);
        when(samStudentMapper.updateSamStudent(any(SamStudent.class))).thenReturn(1);

        SamStudent upd = new SamStudent();
        upd.setStudentId(4L);

        assertEquals(1, service.updateSamStudent(upd));
        verify(dataChangeAuditService, never()).recordDiff(any(), any(), any(), any());
    }

    @Test
    @DisplayName("删除学籍：存在成绩记录时拒绝删除")
    void delete_rejectsWhenGradeRecordExists()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(1L)).thenReturn(1);

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.deleteSamStudentByStudentId(1L));

        assertTrue(e.getMessage().contains("存在成绩记录"));
        verify(samStudentMapper, never()).deleteSamStudentByStudentId(any());
    }

    @Test
    @DisplayName("删除学籍：存在学籍异动记录时拒绝删除")
    void delete_rejectsWhenStatusChangeExists()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(2L)).thenReturn(0);
        when(samStatusChangeMapper.selectSamStatusChangeList(any(SamStatusChange.class)))
                .thenReturn(List.of(new SamStatusChange()));

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.deleteSamStudentByStudentId(2L));

        assertTrue(e.getMessage().contains("存在学籍异动记录"));
    }

    @Test
    @DisplayName("删除学籍：存在证书记录时拒绝删除")
    void delete_rejectsWhenCertificateExists()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(3L)).thenReturn(0);
        when(samStatusChangeMapper.selectSamStatusChangeList(any(SamStatusChange.class))).thenReturn(null);
        when(samCertificateMapper.selectSamCertificateList(any(SamCertificate.class)))
                .thenReturn(List.of(new SamCertificate()));

        ServiceException e = assertThrows(ServiceException.class,
                () -> service.deleteSamStudentByStudentId(3L));

        assertTrue(e.getMessage().contains("存在证书记录"));
    }

    @Test
    @DisplayName("删除学籍：无关联记录时正常删除")
    void delete_successWhenNoAssociations()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(4L)).thenReturn(0);
        when(samStatusChangeMapper.selectSamStatusChangeList(any(SamStatusChange.class))).thenReturn(null);
        when(samCertificateMapper.selectSamCertificateList(any(SamCertificate.class))).thenReturn(null);
        when(samStudentMapper.deleteSamStudentByStudentId(4L)).thenReturn(1);

        assertEquals(1, service.deleteSamStudentByStudentId(4L));
    }

    @Test
    @DisplayName("批量删除：任一行存在成绩记录即整批拒绝")
    void deleteBatch_rejectsOnFirstBlockedRow()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(1L)).thenReturn(0);
        when(samStudentMapper.checkStudentHasGradeRecord(2L)).thenReturn(2);

        assertThrows(ServiceException.class,
                () -> service.deleteSamStudentByStudentIds(new Long[] {1L, 2L}));

        verify(samStudentMapper, never()).deleteSamStudentByStudentIds(any());
    }

    @Test
    @DisplayName("批量删除：全部通过校验后批量删除")
    void deleteBatch_success()
    {
        when(samStudentMapper.checkStudentHasGradeRecord(any())).thenReturn(0);
        when(samStatusChangeMapper.selectSamStatusChangeList(any(SamStatusChange.class))).thenReturn(new ArrayList<>());
        when(samCertificateMapper.selectSamCertificateList(any(SamCertificate.class))).thenReturn(null);
        when(samStudentMapper.deleteSamStudentByStudentIds(any())).thenReturn(2);

        assertEquals(2, service.deleteSamStudentByStudentIds(new Long[] {1L, 2L}));
        verify(samStudentMapper).deleteSamStudentByStudentIds(any());
    }

    @Test
    @DisplayName("同步导入入口：存在成功行时返回汇总信息而非抛异常")
    void importStudent_syncWrapperReturnsSummaryOnPartialSuccess()
    {
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("S1")).thenReturn(null);

        String msg = service.importStudent(List.of(student("S1", "张三")), "tester", false);

        assertTrue(msg.contains("新增 1 条，更新 0 条，失败 0 条"));
    }

    @Test
    @DisplayName("导入：空列表抛业务异常")
    void importStudent_emptyListRejected()
    {
        ServiceException e = assertThrows(ServiceException.class,
                () -> service.importStudent(new ArrayList<>(), "tester", false,
                        SamStudentImportProgressListener.NOOP));
        assertTrue(e.getMessage().contains("导入学籍数据不能为空"));
    }

    @Test
    @DisplayName("导入：逐行字段/外键/身份证冲突/重复学号校验分支")
    void importStudent_rowValidationBranches()
    {
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);

        SamStudent noNo = student("", "张三");
        SamStudent noName = student("S2", "");
        SamStudent noMajor = student("S3", "李四");
        noMajor.setMajorId(null);
        SamStudent noDept = student("S4", "王五");
        noDept.setDeptId(null);
        SamStudent noClass = student("S5", "赵六");
        noClass.setClassId(null);
        SamStudent majorMissing = student("S6", "甲");
        majorMissing.setMajorId(21L);
        SamStudent deptMissing = student("S7", "乙");
        deptMissing.setDeptId(22L);
        SamStudent classMissing = student("S8", "丙");
        classMissing.setClassId(23L);
        SamStudent idCardConflict = student("S9", "丁");
        idCardConflict.setIdCard("IDCARD");
        SamStudent duplicate = student("S10", "戊");

        SamStudent existing9 = student("S9", "旧");
        existing9.setStudentId(5L);
        existing9.setStudentStatus("0");
        SamStudent existing10 = student("S10", "旧");
        existing10.setStudentId(6L);
        existing10.setStudentStatus("0");
        when(samStudentMapper.selectSamStudentByStudentNo("S9")).thenReturn(existing9);
        when(samStudentMapper.countIdCardConflict("IDCARD", 5L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("S10")).thenReturn(existing10);
        when(samStudentMapper.selectSamStudentByStudentNo("S11")).thenReturn(null);

        List<SamStudent> rows = new ArrayList<>(List.of(noNo, noName, noMajor, noDept, noClass,
                majorMissing, deptMissing, classMissing, idCardConflict, duplicate, student("S11", "己")));
        SamStudentImportResult result = service.importStudent(rows, "tester", false,
                SamStudentImportProgressListener.NOOP);

        assertEquals(11, result.getTotal());
        assertEquals(1, result.getInserted());
        assertEquals(10, result.getFailed());
        String msg = result.summaryMessage();
        assertTrue(msg.contains("学号不能为空"));
        assertTrue(msg.contains("姓名不能为空"));
        assertTrue(msg.contains("专业ID不能为空"));
        assertTrue(msg.contains("院系ID不能为空"));
        assertTrue(msg.contains("班级ID不能为空"));
        assertTrue(msg.contains("专业ID 21 不存在"));
        assertTrue(msg.contains("院系ID 22 不存在"));
        assertTrue(msg.contains("班级ID 23 不存在"));
        assertTrue(msg.contains("身份证号已存在于其他学籍记录"));
        assertTrue(msg.contains("学号 S10 已存在"));
        assertEquals("0", duplicate.getStudentStatus(), "学籍状态为空默认补0");
        assertEquals("0", duplicate.getStatus(), "状态为空默认补0");
        verify(samStudentMapper).insertSamStudent(any(SamStudent.class));
        verify(samStudentMapper, never()).updateSamStudent(any());
    }

    @Test
    @DisplayName("导入：单行异常被捕获并转为失败明细，不中断后续行")
    void importStudent_rowExceptionCaptured()
    {
        SamStudent boom = student("S12", "庚");
        SamStudent ok = student("S13", "辛");
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("S12")).thenThrow(new RuntimeException("db error"));
        when(samStudentMapper.selectSamStudentByStudentNo("S13")).thenReturn(null);

        SamStudentImportResult result = service.importStudent(List.of(boom, ok), "tester", false,
                SamStudentImportProgressListener.NOOP);

        assertEquals(2, result.getTotal());
        assertEquals(1, result.getInserted());
        assertEquals(1, result.getFailed());
        assertTrue(result.summaryMessage().contains("第 1 行：db error"));
    }
}
