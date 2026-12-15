package com.yu.sam.facade;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.yu.sam.domain.SamStudent;
import com.yu.sam.service.impl.AcademicWarningEngine;
import com.yu.sam.service.impl.SamStudentServiceImpl;

/**
 * 学籍学位域协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SamCollaborationFacadeImpl implements SamCollaborationFacade
{
    @Autowired
    private AcademicWarningEngine academicWarningEngine;

    @Autowired
    private SamStudentServiceImpl samStudentService;

    @Override
    public Map<String, Object> generateWarningsBatch(Long semesterId)
    {
        return academicWarningEngine.generateWarningsBatch(semesterId);
    }

    @Override
    public SamStudent selectSamStudentByStudentId(Long studentId)
    {
        return samStudentService.selectSamStudentByStudentId(studentId);
    }
}
