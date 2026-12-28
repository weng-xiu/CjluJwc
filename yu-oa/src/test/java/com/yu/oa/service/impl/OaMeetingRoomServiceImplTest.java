package com.yu.oa.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.oa.domain.OaMeetingRoom;
import com.yu.oa.mapper.OaMeetingRoomMapper;

/**
 * 会议室服务 CRUD 委托测试：时间戳补齐与单/批量删除透传。
 */
@ExtendWith(MockitoExtension.class)
class OaMeetingRoomServiceImplTest
{
    @Mock
    private OaMeetingRoomMapper oaMeetingRoomMapper;

    @InjectMocks
    private OaMeetingRoomServiceImpl service;

    @Test
    @DisplayName("查询与新增：按ID/列表透传，新增补创建时间")
    void selectAndInsert()
    {
        OaMeetingRoom room = new OaMeetingRoom();
        when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(1L)).thenReturn(room);
        when(oaMeetingRoomMapper.selectOaMeetingRoomList(room)).thenReturn(List.of(room));
        when(oaMeetingRoomMapper.insertOaMeetingRoom(room)).thenReturn(1);

        assertSame(room, service.selectOaMeetingRoomByRoomId(1L));
        assertEquals(1, service.selectOaMeetingRoomList(room).size());
        assertEquals(1, service.insertOaMeetingRoom(room));
        assertNotNull(room.getCreateTime());
    }

    @Test
    @DisplayName("修改与删除：修改补更新时间，单删/批删透传结果")
    void updateAndDelete()
    {
        OaMeetingRoom room = new OaMeetingRoom();
        when(oaMeetingRoomMapper.updateOaMeetingRoom(room)).thenReturn(1);
        when(oaMeetingRoomMapper.deleteOaMeetingRoomByRoomId(1L)).thenReturn(1);
        when(oaMeetingRoomMapper.deleteOaMeetingRoomByRoomIds(any())).thenReturn(2);

        assertEquals(1, service.updateOaMeetingRoom(room));
        assertNotNull(room.getUpdateTime());
        assertEquals(1, service.deleteOaMeetingRoomByRoomId(1L));
        assertEquals(2, service.deleteOaMeetingRoomByRoomIds(new Long[] { 1L, 2L }));
        verify(oaMeetingRoomMapper).deleteOaMeetingRoomByRoomIds(any());
    }
}
