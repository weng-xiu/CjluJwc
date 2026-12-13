package com.yu.brm.service.impl;

import java.util.List;
import com.yu.common.annotation.DataScope;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.brm.mapper.BrmClassMapper;
import com.yu.brm.domain.BrmClass;

/**
 * 班级Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-08
 */
@Service
public class BrmClassServiceImpl 
{
    @Autowired
    private BrmClassMapper brmClassMapper;

    public BrmClass selectBrmClassByClassId(Long classId)
    {
        return brmClassMapper.selectBrmClassByClassId(classId);
    }

    @DataScope(deptAlias = "d")
    public List<BrmClass> selectBrmClassList(BrmClass brmClass)
    {
        return brmClassMapper.selectBrmClassList(brmClass);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertBrmClass(BrmClass brmClass)
    {
        brmClass.setCreateTime(DateUtils.getNowDate());
        return brmClassMapper.insertBrmClass(brmClass);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateBrmClass(BrmClass brmClass)
    {
        brmClass.setUpdateTime(DateUtils.getNowDate());
        return brmClassMapper.updateBrmClass(brmClass);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmClassByClassId(Long classId)
    {
        return brmClassMapper.deleteBrmClassByClassId(classId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmClassByClassIds(Long[] classIds)
    {
        return brmClassMapper.deleteBrmClassByClassIds(classIds);
    }
}
