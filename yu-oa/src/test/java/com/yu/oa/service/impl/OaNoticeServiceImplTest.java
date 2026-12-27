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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaNotice;
import com.yu.oa.domain.OaNoticeDept;
import com.yu.oa.domain.OaNoticeRead;
import com.yu.oa.mapper.OaNoticeDeptMapper;
import com.yu.oa.mapper.OaNoticeMapper;
import com.yu.oa.mapper.OaNoticeReadMapper;

/**
 * 通知公告服务测试（V8.20 覆盖率爬坡 · yu-oa）：锁定发布/撤回状态、部门范围重建与已读去重计数。
 * Mapper 全部 Mock，不启容器不连库。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaNoticeServiceImplTest
{
    private static final Long NOTICE_ID = 31L;

    @Mock
    private OaNoticeMapper oaNoticeMapper;
    @Mock
    private OaNoticeDeptMapper oaNoticeDeptMapper;
    @Mock
    private OaNoticeReadMapper oaNoticeReadMapper;

    @InjectMocks
    private OaNoticeServiceImpl service;

    private static LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("tester");
        return new LoginUser(1L, 10L, user, Set.of());
    }

    @Test
    @DisplayName("详情查询：命中时装配部门范围，未命中不查子表")
    void selectDetailLoadsDeptListOnlyWhenFound()
    {
        OaNotice notice = new OaNotice();
        notice.setNoticeId(NOTICE_ID);
        List<OaNoticeDept> deptList = List.of(new OaNoticeDept());
        when(oaNoticeMapper.selectOaNoticeByNoticeId(NOTICE_ID)).thenReturn(notice);
        when(oaNoticeDeptMapper.selectOaNoticeDeptByNoticeId(NOTICE_ID)).thenReturn(deptList);

        assertSame(notice, service.selectOaNoticeByNoticeId(NOTICE_ID));
        assertSame(deptList, notice.getDeptList());

        when(oaNoticeMapper.selectOaNoticeByNoticeId(99L)).thenReturn(null);
        assertNull(service.selectOaNoticeByNoticeId(99L));
        verify(oaNoticeDeptMapper, never()).selectOaNoticeDeptByNoticeId(99L);
    }

    @Test
    @DisplayName("列表查询直接委托 Mapper")
    void selectListDelegates()
    {
        OaNotice query = new OaNotice();
        List<OaNotice> list = List.of(new OaNotice());
        when(oaNoticeMapper.selectOaNoticeList(query)).thenReturn(list);
        assertSame(list, service.selectOaNoticeList(query));
    }

    @Test
    @DisplayName("新增：填充发布人/草稿状态并写入部门范围，空范围不落库")
    void insertWritesDeptListAndDefaults()
    {
        when(oaNoticeMapper.insertOaNotice(any(OaNotice.class))).thenReturn(1);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            OaNotice notice = new OaNotice();
            notice.setNoticeId(NOTICE_ID);
            OaNoticeDept dept = new OaNoticeDept();
            notice.setDeptList(new ArrayList<>(List.of(dept)));
            assertEquals(1, service.insertOaNotice(notice));
            assertEquals("0", notice.getPublishStatus());
            assertEquals(0, notice.getReadCount());
            assertEquals(1L, notice.getPublisherId());
            assertEquals("tester", notice.getPublisherName());
            assertNotNull(notice.getCreateTime());
            assertEquals(NOTICE_ID, dept.getNoticeId());
            assertNotNull(dept.getCreateTime());
            verify(oaNoticeDeptMapper).insertOaNoticeDept(dept);

            OaNotice plain = new OaNotice();
            plain.setDeptList(Collections.emptyList());
            assertEquals(1, service.insertOaNotice(plain));
            verify(oaNoticeDeptMapper, times(1)).insertOaNoticeDept(any());
        }
    }

    @Test
    @DisplayName("修改：先清空旧部门范围再重建")
    void updateReplacesDeptList()
    {
        when(oaNoticeMapper.updateOaNotice(any(OaNotice.class))).thenReturn(1);
        OaNotice notice = new OaNotice();
        notice.setNoticeId(NOTICE_ID);
        notice.setDeptList(new ArrayList<>(List.of(new OaNoticeDept())));

        assertEquals(1, service.updateOaNotice(notice));
        assertNotNull(notice.getUpdateTime());
        verify(oaNoticeDeptMapper).deleteOaNoticeDeptByNoticeId(NOTICE_ID);
        verify(oaNoticeDeptMapper).insertOaNoticeDept(any(OaNoticeDept.class));
    }

    @Test
    @DisplayName("删除：单条与批量均先清部门范围与已读记录")
    void deleteRemovesChildrenFirst()
    {
        when(oaNoticeMapper.deleteOaNoticeByNoticeId(NOTICE_ID)).thenReturn(1);
        assertEquals(1, service.deleteOaNoticeByNoticeId(NOTICE_ID));
        verify(oaNoticeDeptMapper).deleteOaNoticeDeptByNoticeId(NOTICE_ID);
        verify(oaNoticeReadMapper).deleteOaNoticeReadByNoticeId(NOTICE_ID);

        Long[] ids = { NOTICE_ID, 32L };
        when(oaNoticeMapper.deleteOaNoticeByNoticeIds(ids)).thenReturn(2);
        assertEquals(2, service.deleteOaNoticeByNoticeIds(ids));
        verify(oaNoticeDeptMapper).deleteOaNoticeDeptByNoticeId(32L);
        verify(oaNoticeReadMapper).deleteOaNoticeReadByNoticeId(32L);
    }

    @Test
    @DisplayName("发布与撤回：分别写入状态 1 与 2 并刷新更新时间")
    void publishAndRevokeUpdateStatus()
    {
        when(oaNoticeMapper.updateOaNotice(any(OaNotice.class))).thenReturn(1);
        assertEquals(1, service.publishOaNotice(NOTICE_ID));
        assertEquals(1, service.revokeOaNotice(NOTICE_ID));

        ArgumentCaptor<OaNotice> captor = ArgumentCaptor.forClass(OaNotice.class);
        verify(oaNoticeMapper, times(2)).updateOaNotice(captor.capture());
        OaNotice published = captor.getAllValues().get(0);
        assertEquals("1", published.getPublishStatus());
        assertNotNull(published.getPublishTime());
        assertNotNull(published.getUpdateTime());
        OaNotice revoked = captor.getAllValues().get(1);
        assertEquals("2", revoked.getPublishStatus());
        assertNotNull(revoked.getUpdateTime());
    }

    @Test
    @DisplayName("已读：重复阅读直接返回，首次阅读写入并递增阅读数")
    void readDeduplicatesAndIncrementsCount()
    {
        when(oaNoticeReadMapper.selectOaNoticeReadByUser(NOTICE_ID, 1L))
                .thenReturn(new OaNoticeRead(), null, null, null);
        when(oaNoticeReadMapper.insertOaNoticeRead(any(OaNoticeRead.class))).thenReturn(1);
        when(oaNoticeMapper.selectOaNoticeByNoticeId(NOTICE_ID))
                .thenReturn(null, noticeWithCount(null), noticeWithCount(5));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            assertEquals(1, service.readOaNotice(NOTICE_ID));
            verify(oaNoticeReadMapper, never()).insertOaNoticeRead(any());

            assertEquals(1, service.readOaNotice(NOTICE_ID));
            assertEquals(1, service.readOaNotice(NOTICE_ID));
            assertEquals(1, service.readOaNotice(NOTICE_ID));
        }

        ArgumentCaptor<OaNoticeRead> readCaptor = ArgumentCaptor.forClass(OaNoticeRead.class);
        verify(oaNoticeReadMapper, times(3)).insertOaNoticeRead(readCaptor.capture());
        OaNoticeRead read = readCaptor.getValue();
        assertEquals(NOTICE_ID, read.getNoticeId());
        assertEquals(1L, read.getUserId());
        assertEquals("tester", read.getUserName());
        assertNotNull(read.getReadTime());
        assertNotNull(read.getCreateTime());

        ArgumentCaptor<OaNotice> updateCaptor = ArgumentCaptor.forClass(OaNotice.class);
        verify(oaNoticeMapper, times(2)).updateOaNotice(updateCaptor.capture());
        assertEquals(1, updateCaptor.getAllValues().get(0).getReadCount());
        assertEquals(6, updateCaptor.getAllValues().get(1).getReadCount());
    }

    private static OaNotice noticeWithCount(Integer count)
    {
        OaNotice notice = new OaNotice();
        notice.setNoticeId(NOTICE_ID);
        notice.setReadCount(count);
        return notice;
    }
}
