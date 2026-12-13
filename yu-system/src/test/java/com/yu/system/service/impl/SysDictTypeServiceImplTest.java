package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysDictData;
import com.yu.common.core.domain.entity.SysDictType;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.dict.DictUtils;
import com.yu.system.mapper.SysDictDataMapper;
import com.yu.system.mapper.SysDictTypeMapper;

/**
 * 字典类型服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>字典缓存是读取侧的唯一性能入口，本类钉住缓存命中、回源、分组排序、
 * 删除保护与改名后的缓存刷新，避免字典数据与缓存长期分裂。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysDictTypeServiceImplTest
{
    @Mock
    private SysDictTypeMapper dictTypeMapper;

    @Mock
    private SysDictDataMapper dictDataMapper;

    @InjectMocks
    private SysDictTypeServiceImpl dictTypeService;

    @Test
    @DisplayName("字典类型查询：列表、全部、按 ID 与按类型均委托 Mapper")
    void queries_delegateToMapper()
    {
        SysDictType query = new SysDictType();
        SysDictType dictType = dictType(1L, "用户状态", "sys_user_status");
        List<SysDictType> types = List.of(dictType);
        when(dictTypeMapper.selectDictTypeList(query)).thenReturn(types);
        when(dictTypeMapper.selectDictTypeAll()).thenReturn(types);
        when(dictTypeMapper.selectDictTypeById(1L)).thenReturn(dictType);
        when(dictTypeMapper.selectDictTypeByType("sys_user_status")).thenReturn(dictType);

        assertSame(types, dictTypeService.selectDictTypeList(query));
        assertSame(types, dictTypeService.selectDictTypeAll());
        assertSame(dictType, dictTypeService.selectDictTypeById(1L));
        assertSame(dictType, dictTypeService.selectDictTypeByType("sys_user_status"));
    }

    @Test
    @DisplayName("字典数据查询：缓存命中时不访问数据库")
    void selectDictDataByType_cacheHitSkipsMapper()
    {
        List<SysDictData> cached = List.of(dictData(1L, "sys_user_status", 1));
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictUtils.when(() -> DictUtils.getDictCache("sys_user_status")).thenReturn(cached);

            assertSame(cached, dictTypeService.selectDictDataByType("sys_user_status"));

            verifyNoInteractions(dictDataMapper);
        }
    }

    @Test
    @DisplayName("字典数据查询：缓存未命中时回源并写回缓存")
    void selectDictDataByType_cacheMissLoadsAndCaches()
    {
        List<SysDictData> loaded = List.of(dictData(1L, "sys_user_status", 1));
        when(dictDataMapper.selectDictDataByType("sys_user_status")).thenReturn(loaded);
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictUtils.when(() -> DictUtils.getDictCache("sys_user_status")).thenReturn(null);

            assertSame(loaded, dictTypeService.selectDictDataByType("sys_user_status"));

            dictUtils.verify(() -> DictUtils.setDictCache("sys_user_status", loaded));
        }
    }

    @Test
    @DisplayName("字典数据查询：数据库无数据时返回 null 且不写空缓存")
    void selectDictDataByType_emptyResultReturnsNull()
    {
        when(dictDataMapper.selectDictDataByType("missing")).thenReturn(List.of());
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictUtils.when(() -> DictUtils.getDictCache("missing")).thenReturn(null);

            assertNull(dictTypeService.selectDictDataByType("missing"));

            dictUtils.verify(() -> DictUtils.setDictCache(eq("missing"), any()), never());
        }
    }

    @Test
    @DisplayName("删除字典类型：已分配字典数据时拒绝删除并保留缓存")
    void deleteDictType_assignedTypeIsRejected()
    {
        SysDictType dictType = dictType(1L, "用户状态", "sys_user_status");
        when(dictTypeMapper.selectDictTypeById(1L)).thenReturn(dictType);
        when(dictDataMapper.countDictDataByType("sys_user_status")).thenReturn(2);
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            ServiceException ex = assertThrows(ServiceException.class,
                    () -> dictTypeService.deleteDictTypeByIds(new Long[] { 1L }));

            assertTrue(ex.getMessage().contains("已分配"));
            verify(dictTypeMapper, never()).deleteDictTypeById(any());
            dictUtils.verify(() -> DictUtils.removeDictCache(any()), never());
        }
    }

    @Test
    @DisplayName("删除字典类型：未分配时删除并逐项清除缓存")
    void deleteDictType_unassignedTypeDeletesAndEvicts()
    {
        SysDictType first = dictType(1L, "用户状态", "sys_user_status");
        SysDictType second = dictType(2L, "审批状态", "sys_approval_status");
        when(dictTypeMapper.selectDictTypeById(1L)).thenReturn(first);
        when(dictTypeMapper.selectDictTypeById(2L)).thenReturn(second);
        when(dictDataMapper.countDictDataByType("sys_user_status")).thenReturn(0);
        when(dictDataMapper.countDictDataByType("sys_approval_status")).thenReturn(0);
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictTypeService.deleteDictTypeByIds(new Long[] { 1L, 2L });

            verify(dictTypeMapper).deleteDictTypeById(1L);
            verify(dictTypeMapper).deleteDictTypeById(2L);
            dictUtils.verify(() -> DictUtils.removeDictCache("sys_user_status"));
            dictUtils.verify(() -> DictUtils.removeDictCache("sys_approval_status"));
        }
    }

    @Test
    @DisplayName("加载字典缓存：只加载启用数据，按类型分组并按字典排序")
    void loadingDictCache_groupsEnabledDataAndSorts()
    {
        SysDictData later = dictData(2L, "sys_user_status", 20);
        SysDictData first = dictData(1L, "sys_user_status", 10);
        SysDictData other = dictData(3L, "sys_approval_status", 1);
        when(dictDataMapper.selectDictDataList(any())).thenReturn(List.of(later, other, first));
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictTypeService.loadingDictCache();

            ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
            ArgumentCaptor<List<SysDictData>> valueCaptor = ArgumentCaptor.forClass(List.class);
            dictUtils.verify(() -> DictUtils.setDictCache(keyCaptor.capture(), valueCaptor.capture()), times(2));
            Map<String, List<SysDictData>> cached = IntStream.range(0, keyCaptor.getAllValues().size())
                    .boxed()
                    .collect(Collectors.toMap(index -> keyCaptor.getAllValues().get(index),
                            valueCaptor.getAllValues()::get));
            assertEquals(List.of(first, later), cached.get("sys_user_status"));
            assertEquals(List.of(other), cached.get("sys_approval_status"));
            ArgumentCaptor<SysDictData> queryCaptor = ArgumentCaptor.forClass(SysDictData.class);
            verify(dictDataMapper).selectDictDataList(queryCaptor.capture());
            assertEquals("0", queryCaptor.getValue().getStatus());
        }
    }

    @Test
    @DisplayName("重置字典缓存：先清空再按数据库重新加载")
    void resetDictCache_clearsThenLoads()
    {
        when(dictDataMapper.selectDictDataList(any())).thenReturn(List.of(dictData(1L, "sys_user_status", 1)));
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            dictTypeService.resetDictCache();

            dictUtils.verify(DictUtils::clearDictCache);
            dictUtils.verify(() -> DictUtils.setDictCache(eq("sys_user_status"), any()));
        }
    }

    @Test
    @DisplayName("新增字典类型：写入成功才初始化缓存，失败不触碰缓存")
    void insertDictType_cachesOnlyOnSuccess()
    {
        SysDictType dictType = dictType(null, "用户状态", "sys_user_status");
        when(dictTypeMapper.insertDictType(dictType)).thenReturn(1, 0);
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            assertEquals(1, dictTypeService.insertDictType(dictType));
            assertEquals(0, dictTypeService.insertDictType(dictType));

            dictUtils.verify(() -> DictUtils.setDictCache("sys_user_status", null), times(1));
        }
    }

    @Test
    @DisplayName("修改字典类型：同步字典数据并刷新新类型缓存")
    void updateDictType_renamesDataAndRefreshesCache()
    {
        SysDictType oldDict = dictType(1L, "用户状态", "sys_user_status");
        SysDictType newDict = dictType(1L, "用户状态", "sys_user_state");
        List<SysDictData> renamed = List.of(dictData(1L, "sys_user_state", 1));
        when(dictTypeMapper.selectDictTypeById(1L)).thenReturn(oldDict);
        when(dictTypeMapper.updateDictType(newDict)).thenReturn(1);
        when(dictDataMapper.selectDictDataByType("sys_user_state")).thenReturn(renamed);
        try (MockedStatic<DictUtils> dictUtils = mockStatic(DictUtils.class))
        {
            assertEquals(1, dictTypeService.updateDictType(newDict));

            verify(dictDataMapper).updateDictDataType("sys_user_status", "sys_user_state");
            dictUtils.verify(() -> DictUtils.setDictCache("sys_user_state", renamed));
        }
    }

    @Test
    @DisplayName("字典类型唯一性：同 ID 可修改，不同 ID 或新记录冲突均判重")
    void checkDictTypeUnique_distinguishesSameAndDifferentType()
    {
        SysDictType current = dictType(2L, "用户状态", "sys_user_status");
        when(dictTypeMapper.checkDictTypeUnique("sys_user_status"))
                .thenReturn(null, dictType(2L, "用户状态", "sys_user_status"),
                        dictType(3L, "用户状态", "sys_user_status"), null);

        assertTrue(dictTypeService.checkDictTypeUnique(current));
        assertTrue(dictTypeService.checkDictTypeUnique(current));
        assertFalse(dictTypeService.checkDictTypeUnique(current));
        assertTrue(dictTypeService.checkDictTypeUnique(dictType(null, "用户状态", "sys_user_status")));
    }

    private static SysDictType dictType(Long id, String name, String type)
    {
        SysDictType dictType = new SysDictType();
        dictType.setDictId(id);
        dictType.setDictName(name);
        dictType.setDictType(type);
        return dictType;
    }

    private static SysDictData dictData(Long code, String type, int sort)
    {
        SysDictData data = new SysDictData();
        data.setDictCode(code);
        data.setDictType(type);
        data.setDictSort((long) sort);
        return data;
    }
}
