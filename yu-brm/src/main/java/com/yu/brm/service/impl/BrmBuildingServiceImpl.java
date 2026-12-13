package com.yu.brm.service.impl;

import java.util.List;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.brm.mapper.BrmBuildingMapper;
import com.yu.brm.mapper.BrmClassroomMapper;
import com.yu.brm.domain.BrmBuilding;
import com.yu.brm.domain.BrmClassroom;

/**
 * 教学楼Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-08
 */
@Service
public class BrmBuildingServiceImpl 
{
    @Autowired
    private BrmBuildingMapper brmBuildingMapper;

    @Autowired
    private BrmClassroomMapper brmClassroomMapper;

    public BrmBuilding selectBrmBuildingByBuildingId(Long buildingId)
    {
        return brmBuildingMapper.selectBrmBuildingByBuildingId(buildingId);
    }

    public List<BrmBuilding> selectBrmBuildingList(BrmBuilding brmBuilding)
    {
        return brmBuildingMapper.selectBrmBuildingList(brmBuilding);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertBrmBuilding(BrmBuilding brmBuilding)
    {
        brmBuilding.setCreateTime(DateUtils.getNowDate());
        return brmBuildingMapper.insertBrmBuilding(brmBuilding);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateBrmBuilding(BrmBuilding brmBuilding)
    {
        brmBuilding.setUpdateTime(DateUtils.getNowDate());
        return brmBuildingMapper.updateBrmBuilding(brmBuilding);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmBuildingByBuildingId(Long buildingId)
    {
        BrmClassroom query = new BrmClassroom();
        query.setBuildingId(buildingId);
        List<BrmClassroom> classrooms = brmClassroomMapper.selectBrmClassroomList(query);
        if (classrooms != null && !classrooms.isEmpty())
        {
            throw new ServiceException("该教学楼下存在教室，不允许删除");
        }
        return brmBuildingMapper.deleteBrmBuildingByBuildingId(buildingId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteBrmBuildingByBuildingIds(Long[] buildingIds)
    {
        for (Long buildingId : buildingIds)
        {
            BrmClassroom query = new BrmClassroom();
            query.setBuildingId(buildingId);
            List<BrmClassroom> classrooms = brmClassroomMapper.selectBrmClassroomList(query);
            if (classrooms != null && !classrooms.isEmpty())
            {
                throw new ServiceException("该教学楼下存在教室，不允许删除");
            }
        }
        return brmBuildingMapper.deleteBrmBuildingByBuildingIds(buildingIds);
    }
}
