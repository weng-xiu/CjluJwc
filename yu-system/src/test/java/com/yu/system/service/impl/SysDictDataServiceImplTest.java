package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysDictData;
import com.yu.common.utils.dict.DictUtils;
import com.yu.system.mapper.SysDictDataMapper;

/**
 * 字典数据服务测试，重点钉住写入成功后刷新缓存、写入失败不刷新。
 */
@ExtendWith(MockitoExtension.class)
class SysDictDataServiceImplTest
{
    @Mock
    private SysDictDataMapper dictDataMapper;

    @InjectMocks
    private SysDictDataServiceImpl service;

    @Test
    @DisplayName("列表、标签与详情查询委托 Mapper")
    void queries_delegate()
    {
        SysDictData data = data(1L, "sys_status", "0", "正常");
        List<SysDictData> rows = List.of(data);
        when(dictDataMapper.selectDictDataList(any())).thenReturn(rows);
        when(dictDataMapper.selectDictLabel("sys_status", "0")).thenReturn("正常");
        when(dictDataMapper.selectDictDataById(1L)).thenReturn(data);

        assertSame(rows, service.selectDictDataList(new SysDictData()));
        assertEquals("正常", service.selectDictLabel("sys_status", "0"));
        assertSame(data, service.selectDictDataById(1L));
    }

    @Test
    @DisplayName("批量删除逐条刷新对应字典类型缓存")
    void deleteByIds_refreshesCachePerType()
    {
        SysDictData first = data(1L, "sys_status", "0", "正常");
        SysDictData second = data(2L, "sys_status", "1", "停用");
        List<SysDictData> rows = List.of(first, second);
        when(dictDataMapper.selectDictDataById(1L)).thenReturn(first);
        when(dictDataMapper.selectDictDataById(2L)).thenReturn(second);
        when(dictDataMapper.selectDictDataByType("sys_status")).thenReturn(rows);

        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            service.deleteDictDataByIds(new Long[] { 1L, 2L });
            verify(dictDataMapper).deleteDictDataById(1L);
            verify(dictDataMapper).deleteDictDataById(2L);
            dictUtils.verify(() -> DictUtils.setDictCache("sys_status", rows), times(2));
        }
    }

    @Test
    @DisplayName("新增成功刷新缓存，影响行数为零时不刷新")
    void insert_onlyRefreshesOnSuccess()
    {
        SysDictData data = data(1L, "sys_status", "0", "正常");
        List<SysDictData> rows = List.of(data);
        when(dictDataMapper.insertDictData(data)).thenReturn(1, 0);
        when(dictDataMapper.selectDictDataByType("sys_status")).thenReturn(rows);

        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            assertEquals(1, service.insertDictData(data));
            assertEquals(0, service.insertDictData(data));
            verify(dictDataMapper, times(1)).selectDictDataByType("sys_status");
            dictUtils.verify(() -> DictUtils.setDictCache("sys_status", rows), times(1));
        }
    }

    @Test
    @DisplayName("修改成功刷新缓存，影响行数为零时不刷新")
    void update_onlyRefreshesOnSuccess()
    {
        SysDictData data = data(1L, "sys_status", "0", "正常");
        List<SysDictData> rows = List.of(data);
        when(dictDataMapper.updateDictData(data)).thenReturn(1, 0);
        when(dictDataMapper.selectDictDataByType("sys_status")).thenReturn(rows);

        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            assertEquals(1, service.updateDictData(data));
            assertEquals(0, service.updateDictData(data));
            verify(dictDataMapper, times(1)).selectDictDataByType("sys_status");
            dictUtils.verify(() -> DictUtils.setDictCache("sys_status", rows), times(1));
        }
    }

    private static SysDictData data(Long code, String type, String value, String label)
    {
        SysDictData data = new SysDictData();
        data.setDictCode(code);
        data.setDictType(type);
        data.setDictValue(value);
        data.setDictLabel(label);
        return data;
    }
}
