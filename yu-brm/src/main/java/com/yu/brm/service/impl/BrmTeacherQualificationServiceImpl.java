package com.yu.brm.service.impl;

import java.util.List;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.brm.mapper.BrmTeacherQualificationMapper;
import com.yu.brm.domain.BrmTeacherQualification;

/**
 * 教师授课资格Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-08
 */
@Service
public class BrmTeacherQualificationServiceImpl 
{
    @Autowired
    private BrmTeacherQualificationMapper brmTeacherQualificationMapper;

    public BrmTeacherQualification selectBrmTeacherQualificationByQualId(Long qualId)
    {
        return brmTeacherQualificationMapper.selectBrmTeacherQualificationByQualId(qualId);
    }

    public List<BrmTeacherQualification> selectBrmTeacherQualificationList(BrmTeacherQualification brmTeacherQualification)
    {
        return brmTeacherQualificationMapper.selectBrmTeacherQualificationList(brmTeacherQualification);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertBrmTeacherQualification(BrmTeacherQualification brmTeacherQualification)
    {
        brmTeacherQualification.setCreateTime(DateUtils.getNowDate());
        return brmTeacherQualificationMapper.insertBrmTeacherQualification(brmTeacherQualification);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateBrmTeacherQualification(BrmTeacherQualification brmTeacherQualification)
    {
        brmTeacherQualification.setUpdateTime(DateUtils.getNowDate());
        return brmTeacherQualificationMapper.updateBrmTeacherQualification(brmTeacherQualification);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmTeacherQualificationByQualId(Long qualId)
    {
        return brmTeacherQualificationMapper.deleteBrmTeacherQualificationByQualId(qualId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmTeacherQualificationByQualIds(Long[] qualIds)
    {
        return brmTeacherQualificationMapper.deleteBrmTeacherQualificationByQualIds(qualIds);
    }
}
