package com.yu.common.utils.dict;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alibaba.fastjson2.JSONArray;
import com.yu.common.constant.CacheConstants;
import com.yu.common.core.domain.entity.SysDictData;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.utils.spring.SpringUtils;

/**
 * 字典工具测试（V8.21 覆盖率爬坡 · yu-common）：锁定缓存键拼接、单值/多值标签与值互转、
 * 缺失值与未知值回退空串、全量标签拼接及缓存清理。RedisCache 与 SpringUtils 静态入口全部 Mock。
 */
@ExtendWith(MockitoExtension.class)
class DictUtilsTest
{
    private static final String DICT_TYPE = "sys_user_sex";
    private static final String CACHE_KEY = CacheConstants.SYS_DICT_KEY + DICT_TYPE;

    @Mock
    private RedisCache redisCache;

    private static List<SysDictData> dictDatas()
    {
        SysDictData male = new SysDictData();
        male.setDictLabel("男");
        male.setDictValue("0");
        SysDictData female = new SysDictData();
        female.setDictLabel("女");
        female.setDictValue("1");
        return List.of(male, female);
    }

    private MockedStatic<SpringUtils> mockSpring()
    {
        MockedStatic<SpringUtils> spring = mockStatic(SpringUtils.class);
        spring.when(() -> SpringUtils.getBean(RedisCache.class)).thenReturn(redisCache);
        return spring;
    }

    @Test
    @DisplayName("缓存写入、删除与清空按约定键操作 Redis")
    void cacheWriteRemoveClear()
    {
        List<SysDictData> datas = dictDatas();
        when(redisCache.keys(CacheConstants.SYS_DICT_KEY + "*")).thenReturn(Set.of(CACHE_KEY));

        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            DictUtils.setDictCache(DICT_TYPE, datas);
            verify(redisCache).setCacheObject(CACHE_KEY, datas);

            DictUtils.removeDictCache(DICT_TYPE);
            verify(redisCache).deleteObject(CACHE_KEY);

            DictUtils.clearDictCache();
            Collection<String> keys = Set.of(CACHE_KEY);
            verify(redisCache).deleteObject(keys);
        }
        assertEquals("sys_dict:demo", DictUtils.getCacheKey("demo"));
    }

    @Test
    @DisplayName("缓存读取命中时转为字典列表，未命中返回 null")
    void getDictCacheReturnsListOrNull()
    {
        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(JSONArray.from(dictDatas()), (JSONArray) null);

        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            List<SysDictData> hit = DictUtils.getDictCache(DICT_TYPE);
            assertEquals(2, hit.size());
            assertEquals("男", hit.get(0).getDictLabel());
            assertEquals("0", hit.get(0).getDictValue());
            assertNull(DictUtils.getDictCache(DICT_TYPE));
        }
    }

    @Test
    @DisplayName("字典值转标签：单值、多值拼接、未知值与空缓存")
    void getDictLabelHandlesSingleMultiAndMissing()
    {
        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(JSONArray.from(dictDatas()));

        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            assertEquals("男", DictUtils.getDictLabel(DICT_TYPE, "0"));
            assertEquals("", DictUtils.getDictLabel(DICT_TYPE, "9"));
            assertEquals("男,女", DictUtils.getDictLabel(DICT_TYPE, "0,1"));
            assertEquals("男", DictUtils.getDictLabel(DICT_TYPE, "0,9"));
            assertEquals("女", DictUtils.getDictLabel(DICT_TYPE, "1", ";"));
            assertEquals("男;女", DictUtils.getDictLabel(DICT_TYPE, "0;1", ";"));
            assertEquals("", DictUtils.getDictLabel(DICT_TYPE, ""));
            assertEquals("", DictUtils.getDictLabel(DICT_TYPE, null));
        }

        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(null);
        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            assertEquals("", DictUtils.getDictLabel(DICT_TYPE, "0"));
        }
    }

    @Test
    @DisplayName("字典标签转值：单值、多值拼接、未知值与空缓存")
    void getDictValueHandlesSingleMultiAndMissing()
    {
        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(JSONArray.from(dictDatas()));

        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            assertEquals("0", DictUtils.getDictValue(DICT_TYPE, "男"));
            assertEquals("", DictUtils.getDictValue(DICT_TYPE, "未知"));
            assertEquals("0,1", DictUtils.getDictValue(DICT_TYPE, "男,女"));
            assertEquals("0", DictUtils.getDictValue(DICT_TYPE, "男,未知"));
            assertEquals("1", DictUtils.getDictValue(DICT_TYPE, "女", ";"));
            assertEquals("0;1", DictUtils.getDictValue(DICT_TYPE, "男;女", ";"));
            assertEquals("", DictUtils.getDictValue(DICT_TYPE, ""));
            assertEquals("", DictUtils.getDictValue(DICT_TYPE, null));
        }

        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(null);
        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            assertEquals("", DictUtils.getDictValue(DICT_TYPE, "男"));
        }
    }

    @Test
    @DisplayName("全量标签按逗号拼接，空缓存返回空串")
    void getDictLabelsJoinsAllLabels()
    {
        when(redisCache.getCacheObject(CACHE_KEY)).thenReturn(JSONArray.from(dictDatas()), (JSONArray) null);

        try (MockedStatic<SpringUtils> spring = mockSpring())
        {
            assertEquals("男,女", DictUtils.getDictLabels(DICT_TYPE));
            assertEquals("", DictUtils.getDictLabels(DICT_TYPE));
        }
    }
}
