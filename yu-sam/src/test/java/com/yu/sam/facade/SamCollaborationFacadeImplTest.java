package com.yu.sam.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.sam.service.impl.AcademicWarningEngine;
import com.yu.sam.service.impl.SamStudentServiceImpl;

/**
 * 学籍学位域协作门面：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SamCollaborationFacadeImplTest
{
    @Mock
    private AcademicWarningEngine academicWarningEngine;

    @Mock
    private SamStudentServiceImpl samStudentService;

    @InjectMocks
    private SamCollaborationFacadeImpl facade;

    @Test
    @DisplayName("AcademicWarningEngine 方法原样委托")
    void delegates_academicWarningEngine()
    {
        facade.generateWarningsBatch(0L);
        verify(academicWarningEngine).generateWarningsBatch(0L);
    }

    @Test
    @DisplayName("SamStudentServiceImpl 方法原样委托")
    void delegates_samStudentService()
    {
        facade.selectSamStudentByStudentId(0L);
        verify(samStudentService).selectSamStudentByStudentId(0L);
    }
}
