package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamStudentImportResult;
import com.yu.sam.mapper.SamStudentMapper;

/**
 * 学籍导入结构化结果与逐行进度测试，锁定同步/异步共用的事务口径。
 */
@ExtendWith(MockitoExtension.class)
class SamStudentImportServiceTest
{
    @Mock
    private SamStudentMapper samStudentMapper;

    @InjectMocks
    private SamStudentServiceImpl service;

    @Test
    @DisplayName("部分失败时保留成功行，并逐行上报进度")
    void importStudent_partialFailureReportsProgress()
    {
        SamStudent invalid = new SamStudent();
        SamStudent valid = student("20210001", "赵六");
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("20210001")).thenReturn(null);
        List<String> progress = new ArrayList<>();

        SamStudentImportResult result = service.importStudent(List.of(invalid, valid), "tester", false,
                (processed, total) -> progress.add(processed + "/" + total));

        assertEquals(2, result.getTotal());
        assertEquals(1, result.getInserted());
        assertEquals(0, result.getUpdated());
        assertEquals(1, result.getFailed());
        assertEquals(1, result.successCount());
        assertTrue(result.summaryMessage().contains("第 1 行：学号不能为空"));
        assertEquals(List.of("0/2", "1/2", "2/2"), progress);
        verify(samStudentMapper).insertSamStudent(valid);
    }

    @Test
    @DisplayName("更新已存在且未毕业学籍时复用原 ID 与操作人")
    void importStudent_updatesExistingWhenAllowed()
    {
        SamStudent input = student("20210001", "赵六");
        SamStudent existing = student("20210001", "赵六");
        existing.setStudentId(9L);
        existing.setStudentStatus("0");
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("20210001")).thenReturn(existing);

        SamStudentImportResult result = service.importStudent(List.of(input), "tester", true,
                (processed, total) ->
                {
                });

        assertEquals(1, result.getUpdated());
        assertEquals(0, result.getInserted());
        assertEquals(9L, input.getStudentId());
        assertEquals("tester", input.getUpdateBy());
        verify(samStudentMapper).updateSamStudent(input);
        verify(samStudentMapper, never()).insertSamStudent(any());
    }

    @Test
    @DisplayName("已毕业学籍即使开启更新也不覆盖")
    void importStudent_neverOverwritesGraduatedStudent()
    {
        SamStudent input = student("20210001", "赵六");
        SamStudent existing = student("20210001", "赵六");
        existing.setStudentId(9L);
        existing.setStudentStatus("3");
        when(samStudentMapper.countMajorExists(11L)).thenReturn(1);
        when(samStudentMapper.countDeptExists(12L)).thenReturn(1);
        when(samStudentMapper.countClassExists(13L)).thenReturn(1);
        when(samStudentMapper.selectSamStudentByStudentNo("20210001")).thenReturn(existing);

        SamStudentImportResult result = service.importStudent(List.of(input), "tester", true,
                (processed, total) ->
                {
                });

        assertEquals(1, result.getFailed());
        assertTrue(result.summaryMessage().contains("已毕业，不允许覆盖"));
        verify(samStudentMapper, never()).updateSamStudent(any());
        verify(samStudentMapper, never()).insertSamStudent(any());
    }

    @Test
    @DisplayName("同步入口在全量失败时仍抛业务异常")
    void importStudent_syncEntryThrowsWhenAllRowsFail()
    {
        ServiceException error = assertThrows(ServiceException.class,
                () -> service.importStudent(List.of(new SamStudent()), "tester", false));

        assertTrue(error.getMessage().contains("新增 0 条，更新 0 条，失败 1 条"));
        verify(samStudentMapper, never()).insertSamStudent(any());
    }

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
}
