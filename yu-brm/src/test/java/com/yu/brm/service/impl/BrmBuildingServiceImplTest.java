package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmBuilding;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.mapper.BrmBuildingMapper;
import com.yu.brm.mapper.BrmClassroomMapper;
import com.yu.common.exception.ServiceException;

/**
 * 教学楼服务测试（G5 覆盖率爬坡 · V6.23 · yu-brm）。
 *
 * <p>核心规则是删除前的教室占用守卫——教学楼下仍挂教室时物理删除会导致教室外键悬空。
 * 写操作只补时间戳，查询纯委托。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmBuildingServiceImplTest
{
    @Mock
    private BrmBuildingMapper brmBuildingMapper;

    @Mock
    private BrmClassroomMapper brmClassroomMapper;

    @InjectMocks
    private BrmBuildingServiceImpl buildingService;

    private BrmBuilding building(Long id)
    {
        BrmBuilding b = new BrmBuilding();
        b.setBuildingId(id);
        return b;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmBuilding one = building(1L);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(1L)).thenReturn(one);
        when(brmBuildingMapper.selectBrmBuildingList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, buildingService.selectBrmBuildingByBuildingId(1L));
        assertEquals(1, buildingService.selectBrmBuildingList(new BrmBuilding()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmBuilding b = building(null);
        when(brmBuildingMapper.insertBrmBuilding(b)).thenReturn(1);
        assertEquals(1, buildingService.insertBrmBuilding(b));
        assertTrue(b.getCreateTime() != null);

        BrmBuilding u = building(2L);
        when(brmBuildingMapper.updateBrmBuilding(u)).thenReturn(1);
        assertEquals(1, buildingService.updateBrmBuilding(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除单个：教学楼下无教室时放行删除")
    void deleteById_noClassroomSucceeds()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenReturn(Collections.emptyList());
        when(brmBuildingMapper.deleteBrmBuildingByBuildingId(1L)).thenReturn(1);

        assertEquals(1, buildingService.deleteBrmBuildingByBuildingId(1L));
        verify(brmBuildingMapper).deleteBrmBuildingByBuildingId(1L);
    }

    @Test
    @DisplayName("删除单个：教学楼下仍有教室，抛业务异常且不删除")
    void deleteById_hasClassroomBlocks()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any()))
                .thenReturn(Collections.singletonList(new BrmClassroom()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> buildingService.deleteBrmBuildingByBuildingId(1L));
        assertTrue(ex.getMessage().contains("教室"));
        verify(brmBuildingMapper, never()).deleteBrmBuildingByBuildingId(any());
    }

    @Test
    @DisplayName("批量删除：全部无教室时透传数组删除")
    void deleteByIds_allCleanSucceeds()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenReturn(Collections.emptyList());
        Long[] ids = { 1L, 2L };
        when(brmBuildingMapper.deleteBrmBuildingByBuildingIds(ids)).thenReturn(2);

        assertEquals(2, buildingService.deleteBrmBuildingByBuildingIds(ids));
    }

    @Test
    @DisplayName("批量删除：某教学楼下有教室，前置循环即中断，不执行批量删除")
    void deleteByIds_occupiedAborts()
    {
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenAnswer(inv -> {
            BrmClassroom q = inv.getArgument(0);
            return Long.valueOf(2L).equals(q.getBuildingId())
                    ? Collections.singletonList(new BrmClassroom())
                    : Collections.emptyList();
        });

        assertThrows(ServiceException.class,
                () -> buildingService.deleteBrmBuildingByBuildingIds(new Long[] { 1L, 2L }));
        verify(brmBuildingMapper, never()).deleteBrmBuildingByBuildingIds(any());
    }
}
