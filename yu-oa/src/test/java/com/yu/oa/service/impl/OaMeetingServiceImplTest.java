package com.yu.oa.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaMeeting;
import com.yu.oa.domain.OaMeetingMinutes;
import com.yu.oa.domain.OaMeetingParticipant;
import com.yu.oa.domain.OaMeetingRoom;
import com.yu.oa.mapper.OaMeetingMapper;
import com.yu.oa.mapper.OaMeetingMinutesMapper;
import com.yu.oa.mapper.OaMeetingParticipantMapper;
import com.yu.oa.mapper.OaMeetingRoomMapper;

/**
 * 会议服务测试（V8.20 覆盖率爬坡 · yu-oa）：锁定时间冲突与容量校验、参会人重建、纪要新增/更新与签到。
 * Mapper 全部 Mock，不启容器不连库。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaMeetingServiceImplTest
{
    private static final Long MEETING_ID = 21L;
    private static final Long ROOM_ID = 7L;

    @Mock
    private OaMeetingMapper oaMeetingMapper;
    @Mock
    private OaMeetingParticipantMapper oaMeetingParticipantMapper;
    @Mock
    private OaMeetingMinutesMapper oaMeetingMinutesMapper;
    @Mock
    private OaMeetingRoomMapper oaMeetingRoomMapper;

    @InjectMocks
    private OaMeetingServiceImpl service;

    private static LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("tester");
        return new LoginUser(1L, 10L, user, Set.of());
    }

    private static OaMeeting meeting(Long id, Long roomId)
    {
        OaMeeting meeting = new OaMeeting();
        meeting.setMeetingId(id);
        meeting.setRoomId(roomId);
        meeting.setStartTime(new Date(1000L));
        meeting.setEndTime(new Date(2000L));
        return meeting;
    }

    private static OaMeetingRoom room(Integer capacity)
    {
        OaMeetingRoom room = new OaMeetingRoom();
        room.setRoomId(ROOM_ID);
        room.setCapacity(capacity);
        return room;
    }

    @Test
    @DisplayName("详情查询：命中时装配参会人与纪要，未命中不查子表")
    void selectDetailLoadsChildrenOnlyWhenFound()
    {
        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        List<OaMeetingParticipant> participants = List.of(new OaMeetingParticipant());
        OaMeetingMinutes minutes = new OaMeetingMinutes();
        when(oaMeetingMapper.selectOaMeetingByMeetingId(MEETING_ID)).thenReturn(meeting);
        when(oaMeetingParticipantMapper.selectOaMeetingParticipantByMeetingId(MEETING_ID)).thenReturn(participants);
        when(oaMeetingMinutesMapper.selectOaMeetingMinutesByMeetingId(MEETING_ID)).thenReturn(minutes);

        assertSame(meeting, service.selectOaMeetingByMeetingId(MEETING_ID));
        assertSame(participants, meeting.getParticipantList());
        assertSame(minutes, meeting.getMinutes());

        when(oaMeetingMapper.selectOaMeetingByMeetingId(99L)).thenReturn(null);
        assertNull(service.selectOaMeetingByMeetingId(99L));
        verify(oaMeetingParticipantMapper, never()).selectOaMeetingParticipantByMeetingId(99L);
    }

    @Test
    @DisplayName("列表查询直接委托 Mapper")
    void selectListDelegates()
    {
        OaMeeting query = new OaMeeting();
        List<OaMeeting> list = List.of(meeting(MEETING_ID, ROOM_ID));
        when(oaMeetingMapper.selectOaMeetingList(query)).thenReturn(list);
        assertSame(list, service.selectOaMeetingList(query));
    }

    @Test
    @DisplayName("冲突校验：关键字段缺失视为无冲突，齐全时按统计数判定")
    void checkConflictHandlesMissingFieldsAndCounts()
    {
        assertFalse(service.checkMeetingConflict(new OaMeeting()));
        assertFalse(service.checkMeetingConflict(meeting(MEETING_ID, null)));
        OaMeeting noStart = meeting(MEETING_ID, ROOM_ID);
        noStart.setStartTime(null);
        assertFalse(service.checkMeetingConflict(noStart));
        OaMeeting noEnd = meeting(MEETING_ID, ROOM_ID);
        noEnd.setEndTime(null);
        assertFalse(service.checkMeetingConflict(noEnd));
        verify(oaMeetingMapper, never()).countMeetingConflict(any());

        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        when(oaMeetingMapper.countMeetingConflict(any())).thenReturn(1, 0);
        assertTrue(service.checkMeetingConflict(meeting));
        assertFalse(service.checkMeetingConflict(meeting));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(oaMeetingMapper, org.mockito.Mockito.times(2)).countMeetingConflict(params.capture());
        Map<String, Object> captured = params.getAllValues().get(0);
        assertEquals(ROOM_ID, captured.get("roomId"));
        assertEquals(meeting.getStartTime(), captured.get("startTime"));
        assertEquals(meeting.getEndTime(), captured.get("endTime"));
        assertEquals(MEETING_ID, captured.get("meetingId"));
    }

    @Test
    @DisplayName("会议室占用查询：透传时间范围参数")
    void roomOccupancyPassesParams()
    {
        Date begin = new Date(1000L);
        Date end = new Date(2000L);
        List<OaMeeting> occupancy = List.of(meeting(MEETING_ID, ROOM_ID));
        when(oaMeetingMapper.selectRoomOccupancy(any())).thenReturn(occupancy);

        assertSame(occupancy, service.roomOccupancy(ROOM_ID, begin, end));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(oaMeetingMapper).selectRoomOccupancy(params.capture());
        assertEquals(ROOM_ID, params.getValue().get("roomId"));
        assertEquals(begin, params.getValue().get("beginTime"));
        assertEquals(end, params.getValue().get("endTime"));
    }

    @Test
    @DisplayName("新增：时间冲突直接拦截，不落库")
    void insertRejectsConflict()
    {
        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        when(oaMeetingMapper.countMeetingConflict(any())).thenReturn(1);
        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.insertOaMeeting(meeting));
        assertEquals("会议室时间冲突，请选择其他时间段", ex.getMessage());
        verify(oaMeetingMapper, never()).insertOaMeeting(any());
        verify(oaMeetingParticipantMapper, never()).insertOaMeetingParticipant(any());
    }

    @Test
    @DisplayName("新增：参会人数超容量抛业务异常")
    void insertRejectsOverCapacity()
    {
        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        meeting.setParticipantList(new ArrayList<>(List.of(new OaMeetingParticipant(), new OaMeetingParticipant())));
        when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(ROOM_ID)).thenReturn(room(2));

        ServiceException ex = assertThrows(ServiceException.class, () -> service.insertOaMeeting(meeting));
        assertTrue(ex.getMessage().contains("参会人数(3)超过会议室容纳人数(2)"));
        verify(oaMeetingMapper, never()).insertOaMeeting(any());
    }

    @Test
    @DisplayName("新增：无会议室、未配置容量或容量非法时不限制人数")
    void insertSkipsCapacityCheckWhenRoomNotLimited()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            OaMeeting noRoom = meeting(MEETING_ID, null);
            assertEquals(0, service.insertOaMeeting(noRoom));

            OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
            meeting.setParticipantList(new ArrayList<>(List.of(new OaMeetingParticipant())));
            when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(ROOM_ID)).thenReturn(null, room(null), room(0));
            assertEquals(0, service.insertOaMeeting(meeting));
            assertEquals(0, service.insertOaMeeting(meeting));
            assertEquals(0, service.insertOaMeeting(meeting));
        }
    }

    @Test
    @DisplayName("新增成功：填充组织者与状态并写入参会人默认值")
    void insertWritesMeetingAndParticipants()
    {
        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        OaMeetingParticipant participant = new OaMeetingParticipant();
        meeting.setParticipantList(new ArrayList<>(List.of(participant)));
        when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(ROOM_ID)).thenReturn(room(5));
        when(oaMeetingMapper.insertOaMeeting(meeting)).thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.insertOaMeeting(meeting));

            assertEquals("0", meeting.getMeetingStatus());
            assertEquals(1L, meeting.getOrganizerId());
            assertEquals("tester", meeting.getOrganizerName());
            assertNotNull(meeting.getCreateTime());
            assertEquals(MEETING_ID, participant.getMeetingId());
            assertEquals("0", participant.getAttendStatus());
            assertEquals("0", participant.getSignStatus());
            assertNotNull(participant.getCreateTime());
            verify(oaMeetingParticipantMapper).insertOaMeetingParticipant(participant);

            OaMeeting noParticipants = meeting(MEETING_ID, ROOM_ID);
            noParticipants.setParticipantList(Collections.emptyList());
            when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(ROOM_ID)).thenReturn(room(5));
            service.insertOaMeeting(noParticipants);
            verify(oaMeetingParticipantMapper, org.mockito.Mockito.times(1)).insertOaMeetingParticipant(any());
        }
    }

    @Test
    @DisplayName("修改：冲突拦截；成功时重建参会人")
    void updateReplacesParticipants()
    {
        OaMeeting conflict = meeting(MEETING_ID, ROOM_ID);
        when(oaMeetingMapper.countMeetingConflict(any())).thenReturn(1);
        assertThrows(RuntimeException.class, () -> service.updateOaMeeting(conflict));
        verify(oaMeetingParticipantMapper, never()).deleteOaMeetingParticipantByMeetingId(any());

        when(oaMeetingMapper.countMeetingConflict(any())).thenReturn(0);
        when(oaMeetingRoomMapper.selectOaMeetingRoomByRoomId(ROOM_ID)).thenReturn(room(5));
        OaMeeting meeting = meeting(MEETING_ID, ROOM_ID);
        meeting.setParticipantList(new ArrayList<>(List.of(new OaMeetingParticipant())));
        when(oaMeetingMapper.updateOaMeeting(meeting)).thenReturn(1);

        assertEquals(1, service.updateOaMeeting(meeting));
        assertNotNull(meeting.getUpdateTime());
        verify(oaMeetingParticipantMapper).deleteOaMeetingParticipantByMeetingId(MEETING_ID);
        verify(oaMeetingParticipantMapper).insertOaMeetingParticipant(any());
    }

    @Test
    @DisplayName("删除：单条与批量均先清参会人与纪要")
    void deleteRemovesChildrenFirst()
    {
        when(oaMeetingMapper.deleteOaMeetingByMeetingId(MEETING_ID)).thenReturn(1);
        assertEquals(1, service.deleteOaMeetingByMeetingId(MEETING_ID));
        verify(oaMeetingParticipantMapper).deleteOaMeetingParticipantByMeetingId(MEETING_ID);
        verify(oaMeetingMinutesMapper).deleteOaMeetingMinutesByMeetingId(MEETING_ID);

        Long[] ids = { MEETING_ID, 22L };
        when(oaMeetingMapper.deleteOaMeetingByMeetingIds(ids)).thenReturn(2);
        assertEquals(2, service.deleteOaMeetingByMeetingIds(ids));
        verify(oaMeetingParticipantMapper).deleteOaMeetingParticipantByMeetingId(22L);
        verify(oaMeetingMinutesMapper).deleteOaMeetingMinutesByMeetingId(22L);
    }

    @Test
    @DisplayName("纪要保存：已存在则更新，不存在则补录记录人")
    void saveMinutesUpdatesOrInserts()
    {
        OaMeetingMinutes exist = new OaMeetingMinutes();
        exist.setMinutesId(8L);
        when(oaMeetingMinutesMapper.selectOaMeetingMinutesByMeetingId(2L)).thenReturn(exist);
        when(oaMeetingMinutesMapper.updateOaMeetingMinutes(any())).thenReturn(1);

        OaMeetingMinutes minutes = new OaMeetingMinutes();
        minutes.setMeetingId(2L);
        minutes.setContent("<p>纪要</p>");
        assertEquals(1, service.saveMinutes(minutes));
        assertEquals(8L, minutes.getMinutesId());
        assertNotNull(minutes.getUpdateTime());
        verify(oaMeetingMinutesMapper).updateOaMeetingMinutes(minutes);
        verify(oaMeetingMinutesMapper, never()).insertOaMeetingMinutes(any());

        when(oaMeetingMinutesMapper.selectOaMeetingMinutesByMeetingId(3L)).thenReturn(null);
        when(oaMeetingMinutesMapper.insertOaMeetingMinutes(any())).thenReturn(1);
        OaMeetingMinutes fresh = new OaMeetingMinutes();
        fresh.setMeetingId(3L);
        fresh.setContent("<p>纪要</p>");
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.saveMinutes(fresh));
        }
        assertEquals(1L, fresh.getRecorderId());
        assertEquals("tester", fresh.getRecorderName());
        assertNotNull(fresh.getCreateTime());
        verify(oaMeetingMinutesMapper).insertOaMeetingMinutes(fresh);
    }

    @Test
    @DisplayName("参会状态与签到：签到写入状态与签到时间")
    void updateParticipantStatusAndSign()
    {
        OaMeetingParticipant participant = new OaMeetingParticipant();
        when(oaMeetingParticipantMapper.updateOaMeetingParticipant(participant)).thenReturn(1);
        assertEquals(1, service.updateParticipantStatus(participant));

        when(oaMeetingParticipantMapper.updateOaMeetingParticipant(any())).thenReturn(1);
        assertEquals(1, service.signMeeting(15L));
        ArgumentCaptor<OaMeetingParticipant> captor = ArgumentCaptor.forClass(OaMeetingParticipant.class);
        verify(oaMeetingParticipantMapper, org.mockito.Mockito.times(2)).updateOaMeetingParticipant(captor.capture());
        OaMeetingParticipant signed = captor.getAllValues().get(1);
        assertEquals(15L, signed.getParticipantId());
        assertEquals("1", signed.getSignStatus());
        assertNotNull(signed.getSignTime());
    }
}
