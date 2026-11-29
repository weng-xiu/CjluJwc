package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.domain.SysNotice;
import com.yu.system.domain.SysNoticeRead;
import com.yu.system.mapper.SysNoticeReadMapper;

/**
 * 公告已读服务测试：空批次保护与查询委托。
 */
@ExtendWith(MockitoExtension.class)
class SysNoticeReadServiceImplTest
{
    @Mock
    private SysNoticeReadMapper noticeReadMapper;

    @InjectMocks
    private SysNoticeReadServiceImpl service;

    @Test
    @DisplayName("标记已读同时写入公告与用户标识")
    void markRead_capturesRecord()
    {
        service.markRead(10L, 20L);

        ArgumentCaptor<SysNoticeRead> captor = ArgumentCaptor.forClass(SysNoticeRead.class);
        verify(noticeReadMapper).insertNoticeRead(captor.capture());
        assertEquals(10L, captor.getValue().getNoticeId());
        assertEquals(20L, captor.getValue().getUserId());
    }

    @Test
    @DisplayName("批量已读：null 与空数组直接返回，非空数组才落库")
    void markReadBatch_ignoresEmptyInput()
    {
        service.markReadBatch(20L, null);
        service.markReadBatch(20L, new Long[0]);
        verifyNoInteractions(noticeReadMapper);

        Long[] ids = { 10L, 11L };
        service.markReadBatch(20L, ids);
        verify(noticeReadMapper).insertNoticeReadBatch(20L, ids);
    }

    @Test
    @DisplayName("未读数量、公告列表、已读用户与清理查询均委托 Mapper")
    void queriesAndCleanup_delegate()
    {
        List<SysNotice> notices = List.of(new SysNotice());
        List<Map<String, Object>> users = List.of(Map.of("userId", 20L));
        when(noticeReadMapper.selectUnreadCount(20L)).thenReturn(3);
        when(noticeReadMapper.selectNoticeListWithReadStatus(20L, 5)).thenReturn(notices);
        when(noticeReadMapper.selectReadUsersByNoticeId(10L, "张")).thenReturn(users);

        assertEquals(3, service.selectUnreadCount(20L));
        assertEquals(notices, service.selectNoticeListWithReadStatus(20L, 5));
        assertEquals(users, service.selectReadUsersByNoticeId(10L, "张"));

        Long[] ids = { 10L, 11L };
        service.deleteByNoticeIds(ids);
        verify(noticeReadMapper).deleteByNoticeIds(ids);
    }
}
