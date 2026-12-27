package com.yu.oa.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaSchedule;
import com.yu.oa.domain.OaScheduleShare;
import com.yu.oa.mapper.OaScheduleMapper;
import com.yu.oa.mapper.OaScheduleShareMapper;

/**
 * 日程服务测试（V8.20 覆盖率爬坡 · yu-oa）：锁定共享人重建、归属人填充与删除联动。
 * Mapper 全部 Mock，不启容器不连库。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaScheduleServiceImplTest
{
    private static final Long SCHEDULE_ID = 41L;

    @Mock
    private OaScheduleMapper oaScheduleMapper;
    @Mock
    private OaScheduleShareMapper oaScheduleShareMapper;

    @InjectMocks
    private OaScheduleServiceImpl service;

    private static LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("tester");
        return new LoginUser(1L, 10L, user, Set.of());
    }

    @Test
    @DisplayName("详情查询：命中时装配共享列表，未命中不查子表")
    void selectDetailLoadsShareListOnlyWhenFound()
    {
        OaSchedule schedule = new OaSchedule();
        schedule.setScheduleId(SCHEDULE_ID);
        List<OaScheduleShare> shareList = List.of(new OaScheduleShare());
        when(oaScheduleMapper.selectOaScheduleByScheduleId(SCHEDULE_ID)).thenReturn(schedule);
        when(oaScheduleShareMapper.selectOaScheduleShareByScheduleId(SCHEDULE_ID)).thenReturn(shareList);

        assertSame(schedule, service.selectOaScheduleByScheduleId(SCHEDULE_ID));
        assertSame(shareList, schedule.getShareList());

        when(oaScheduleMapper.selectOaScheduleByScheduleId(99L)).thenReturn(null);
        assertNull(service.selectOaScheduleByScheduleId(99L));
        verify(oaScheduleShareMapper, never()).selectOaScheduleShareByScheduleId(99L);
    }

    @Test
    @DisplayName("列表查询直接委托 Mapper")
    void selectListDelegates()
    {
        OaSchedule query = new OaSchedule();
        List<OaSchedule> list = List.of(new OaSchedule());
        when(oaScheduleMapper.selectOaScheduleList(query)).thenReturn(list);
        assertSame(list, service.selectOaScheduleList(query));
    }

    @Test
    @DisplayName("新增：填充归属人并写入共享人，空共享不落库")
    void insertWritesSharesAndOwner()
    {
        when(oaScheduleMapper.insertOaSchedule(any(OaSchedule.class))).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            OaSchedule schedule = new OaSchedule();
            schedule.setScheduleId(SCHEDULE_ID);
            OaScheduleShare share = new OaScheduleShare();
            schedule.setShareList(new ArrayList<>(List.of(share)));
            assertEquals(1, service.insertOaSchedule(schedule));
            assertEquals(1L, schedule.getOwnerId());
            assertEquals("tester", schedule.getOwnerName());
            assertNotNull(schedule.getCreateTime());
            assertEquals(SCHEDULE_ID, share.getScheduleId());
            assertNotNull(share.getCreateTime());
            verify(oaScheduleShareMapper).insertOaScheduleShare(share);

            OaSchedule plain = new OaSchedule();
            plain.setShareList(Collections.emptyList());
            assertEquals(1, service.insertOaSchedule(plain));
            verify(oaScheduleShareMapper, times(1)).insertOaScheduleShare(any());
        }
    }

    @Test
    @DisplayName("修改：先清空旧共享人再重建")
    void updateReplacesShares()
    {
        when(oaScheduleMapper.updateOaSchedule(any(OaSchedule.class))).thenReturn(1);
        OaSchedule schedule = new OaSchedule();
        schedule.setScheduleId(SCHEDULE_ID);
        schedule.setShareList(new ArrayList<>(List.of(new OaScheduleShare())));

        assertEquals(1, service.updateOaSchedule(schedule));
        assertNotNull(schedule.getUpdateTime());
        verify(oaScheduleShareMapper).deleteOaScheduleShareByScheduleId(SCHEDULE_ID);
        verify(oaScheduleShareMapper).insertOaScheduleShare(any(OaScheduleShare.class));
    }

    @Test
    @DisplayName("删除：单条与批量均先清共享人")
    void deleteRemovesSharesFirst()
    {
        when(oaScheduleMapper.deleteOaScheduleByScheduleId(SCHEDULE_ID)).thenReturn(1);
        assertEquals(1, service.deleteOaScheduleByScheduleId(SCHEDULE_ID));
        verify(oaScheduleShareMapper).deleteOaScheduleShareByScheduleId(SCHEDULE_ID);

        Long[] ids = { SCHEDULE_ID, 42L };
        when(oaScheduleMapper.deleteOaScheduleByScheduleIds(ids)).thenReturn(2);
        assertEquals(2, service.deleteOaScheduleByScheduleIds(ids));
        verify(oaScheduleShareMapper).deleteOaScheduleShareByScheduleId(42L);
    }
}
