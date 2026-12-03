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
import com.yu.brm.domain.BrmCampus;
import com.yu.brm.mapper.BrmBuildingMapper;
import com.yu.brm.mapper.BrmCampusMapper;
import com.yu.common.exception.ServiceException;

/**
 * 校区服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>锁定真实业务规则：校区名称列表判重（新增拒绝、更新排除自身）、删除前的教学楼占用守卫
 * （批量删除前置循环遇占用即中断）。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmCampusServiceImplTest
{
    @Mock
    private BrmCampusMapper brmCampusMapper;

    @Mock
    private BrmBuildingMapper brmBuildingMapper;

    @InjectMocks
    private BrmCampusServiceImpl campusService;

    private BrmCampus campus(Long id, String name)
    {
        BrmCampus c = new BrmCampus();
        c.setCampusId(id);
        c.setCampusName(name);
        return c;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmCampus one = campus(1L, "武汉校区");
        when(brmCampusMapper.selectBrmCampusByCampusId(1L)).thenReturn(one);
        when(brmCampusMapper.selectBrmCampusList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, campusService.selectBrmCampusByCampusId(1L));
        assertEquals(1, campusService.selectBrmCampusList(new BrmCampus()).size());
    }

    @Test
    @DisplayName("新增：无同名校区时补创建时间并插入")
    void insert_uniqueName_succeeds()
    {
        BrmCampus c = campus(null, "武汉校区");
        when(brmCampusMapper.selectBrmCampusList(any())).thenReturn(Collections.emptyList());
        when(brmCampusMapper.insertBrmCampus(c)).thenReturn(1);

        assertEquals(1, campusService.insertBrmCampus(c));
        assertTrue(c.getCreateTime() != null);
    }

    @Test
    @DisplayName("新增：名称已存在抛业务异常且不插入")
    void insert_duplicateName_throws()
    {
        BrmCampus c = campus(null, "武汉校区");
        when(brmCampusMapper.selectBrmCampusList(any()))
                .thenReturn(Collections.singletonList(campus(9L, "武汉校区")));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> campusService.insertBrmCampus(c));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmCampusMapper, never()).insertBrmCampus(any());
    }

    @Test
    @DisplayName("修改：命中同名但为自身（排除自身）时放行并补更新时间")
    void update_selfExcluded_succeeds()
    {
        BrmCampus c = campus(1L, "武汉校区");
        when(brmCampusMapper.selectBrmCampusList(any()))
                .thenReturn(Collections.singletonList(campus(1L, "武汉校区")));
        when(brmCampusMapper.updateBrmCampus(c)).thenReturn(1);

        assertEquals(1, campusService.updateBrmCampus(c));
        assertTrue(c.getUpdateTime() != null);
    }

    @Test
    @DisplayName("修改：存在他人同名校区时抛异常且不更新")
    void update_otherDuplicate_throws()
    {
        BrmCampus c = campus(1L, "武汉校区");
        when(brmCampusMapper.selectBrmCampusList(any()))
                .thenReturn(Collections.singletonList(campus(9L, "武汉校区")));

        assertThrows(ServiceException.class, () -> campusService.updateBrmCampus(c));
        verify(brmCampusMapper, never()).updateBrmCampus(any());
    }

    @Test
    @DisplayName("删除单个：校区下无教学楼时放行删除")
    void deleteById_noBuilding_succeeds()
    {
        when(brmBuildingMapper.selectBrmBuildingList(any())).thenReturn(Collections.emptyList());
        when(brmCampusMapper.deleteBrmCampusByCampusId(1L)).thenReturn(1);

        assertEquals(1, campusService.deleteBrmCampusByCampusId(1L));
        verify(brmCampusMapper).deleteBrmCampusByCampusId(1L);
    }

    @Test
    @DisplayName("删除单个：校区下仍有教学楼时抛异常且不删除")
    void deleteById_hasBuilding_blocks()
    {
        when(brmBuildingMapper.selectBrmBuildingList(any()))
                .thenReturn(Collections.singletonList(new BrmBuilding()));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> campusService.deleteBrmCampusByCampusId(1L));
        assertTrue(ex.getMessage().contains("教学楼"));
        verify(brmCampusMapper, never()).deleteBrmCampusByCampusId(any());
    }

    @Test
    @DisplayName("批量删除：全部无教学楼时透传数组删除")
    void deleteByIds_allClean_succeeds()
    {
        when(brmBuildingMapper.selectBrmBuildingList(any())).thenReturn(Collections.emptyList());
        Long[] ids = { 1L, 2L };
        when(brmCampusMapper.deleteBrmCampusByCampusIds(ids)).thenReturn(2);

        assertEquals(2, campusService.deleteBrmCampusByCampusIds(ids));
    }

    @Test
    @DisplayName("批量删除：某校区下有教学楼，前置循环中断且不执行批量删除")
    void deleteByIds_occupied_aborts()
    {
        when(brmBuildingMapper.selectBrmBuildingList(any())).thenAnswer(inv -> {
            BrmBuilding q = inv.getArgument(0);
            return Long.valueOf(2L).equals(q.getCampusId())
                    ? Collections.singletonList(new BrmBuilding())
                    : Collections.emptyList();
        });

        assertThrows(ServiceException.class,
                () -> campusService.deleteBrmCampusByCampusIds(new Long[] { 1L, 2L }));
        verify(brmCampusMapper, never()).deleteBrmCampusByCampusIds(any());
    }
}
