package com.yu.oa.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.utils.date.DateUtils;
import com.yu.oa.domain.OaMeetingRoom;
import com.yu.oa.mapper.OaMeetingRoomMapper;

/**
 * 会议室Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-07-13
 */
@Service
public class OaMeetingRoomServiceImpl
{
    @Autowired
    private OaMeetingRoomMapper oaMeetingRoomMapper;

    public OaMeetingRoom selectOaMeetingRoomByRoomId(Long roomId)
    {
        return oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(roomId);
    }

    public List<OaMeetingRoom> selectOaMeetingRoomList(OaMeetingRoom oaMeetingRoom)
    {
        return oaMeetingRoomMapper.selectOaMeetingRoomList(oaMeetingRoom);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertOaMeetingRoom(OaMeetingRoom oaMeetingRoom)
    {
        oaMeetingRoom.setCreateTime(DateUtils.getNowDate());
        return oaMeetingRoomMapper.insertOaMeetingRoom(oaMeetingRoom);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateOaMeetingRoom(OaMeetingRoom oaMeetingRoom)
    {
        oaMeetingRoom.setUpdateTime(DateUtils.getNowDate());
        return oaMeetingRoomMapper.updateOaMeetingRoom(oaMeetingRoom);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteOaMeetingRoomByRoomId(Long roomId)
    {
        return oaMeetingRoomMapper.deleteOaMeetingRoomByRoomId(roomId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteOaMeetingRoomByRoomIds(Long[] roomIds)
    {
        return oaMeetingRoomMapper.deleteOaMeetingRoomByRoomIds(roomIds);
    }
}
