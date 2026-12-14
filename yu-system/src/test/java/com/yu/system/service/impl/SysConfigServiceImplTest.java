package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.constant.CacheConstants;
import com.yu.common.core.redis.RedisCache;
import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysConfig;
import com.yu.system.mapper.SysConfigMapper;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;

/**
 * 参数配置服务测试（G5 覆盖率爬坡 · yu-system）。
 *
 * <p>参数缓存与字段审计共同决定配置变更是否即时、可追溯；本类覆盖缓存命中/回源、
 * 键名迁移、内置参数保护、审计留痕和不存在记录的安全失败。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
class SysConfigServiceImplTest
{
    @Mock
    private SysConfigMapper configMapper;

    @Mock
    private RedisCache redisCache;

    @Mock
    private DataChangeAuditServiceImpl dataChangeAuditService;

    @InjectMocks
    private SysConfigServiceImpl configService;

    @Test
    @DisplayName("按键查询：缓存命中直接返回值，不访问数据库")
    void selectConfigByKey_cacheHitSkipsMapper()
    {
        when(redisCache.getCacheObject(cacheKey("sys.test.key"))).thenReturn("cached");

        assertEquals("cached", configService.selectConfigByKey("sys.test.key"));

        verifyNoInteractions(configMapper);
    }

    @Test
    @DisplayName("按键查询：缓存未命中时回源数据库并按分钟写回缓存")
    void selectConfigByKey_cacheMissLoadsAndCaches()
    {
        SysConfig config = config(1L, "测试配置", "sys.test.key", "db-value", "N");
        when(redisCache.getCacheObject(cacheKey("sys.test.key"))).thenReturn(null);
        when(configMapper.selectConfig(any())).thenReturn(config);

        assertEquals("db-value", configService.selectConfigByKey("sys.test.key"));

        ArgumentCaptor<SysConfig> queryCaptor = ArgumentCaptor.forClass(SysConfig.class);
        verify(configMapper).selectConfig(queryCaptor.capture());
        assertEquals("sys.test.key", queryCaptor.getValue().getConfigKey());
        verify(redisCache).setCacheObject(cacheKey("sys.test.key"), "db-value",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
    }

    @Test
    @DisplayName("按键查询：数据库无记录时返回空串且不写缓存")
    void selectConfigByKey_missingReturnsEmpty()
    {
        when(redisCache.getCacheObject(cacheKey("missing"))).thenReturn(null);
        when(configMapper.selectConfig(any())).thenReturn(null);

        assertEquals("", configService.selectConfigByKey("missing"));

        verify(redisCache, never()).setCacheObject(anyString(), any(), any(Integer.class), any(TimeUnit.class));
    }

    @Test
    @DisplayName("验证码开关：空配置默认开启，明确 false 时关闭")
    void selectCaptchaEnabled_defaultsTrueAndParsesFalse()
    {
        when(redisCache.getCacheObject(cacheKey("sys.account.captchaEnabled"))).thenReturn(null, "false");
        when(configMapper.selectConfig(any())).thenReturn(null);

        assertTrue(configService.selectCaptchaEnabled());
        assertFalse(configService.selectCaptchaEnabled());
    }

    @Test
    @DisplayName("新增参数：写库成功后写缓存并记录新建审计")
    void insertConfig_cachesAndAuditsOnSuccess()
    {
        SysConfig config = config(null, "测试配置", "sys.test.key", "value", "N");
        when(configMapper.insertConfig(config)).thenAnswer(invocation -> {
            invocation.<SysConfig>getArgument(0).setConfigId(10L);
            return 1;
        });

        assertEquals(1, configService.insertConfig(config));

        verify(redisCache).setCacheObject(cacheKey("sys.test.key"), "value",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
        verify(dataChangeAuditService).recordDiff(eq("sys_config"), eq("参数配置"), eq("10"), any());
    }

    @Test
    @DisplayName("新增参数：写库失败时不写缓存也不留审计")
    void insertConfig_failureHasNoSideEffects()
    {
        SysConfig config = config(null, "测试配置", "sys.test.key", "value", "N");
        when(configMapper.insertConfig(config)).thenReturn(0);

        assertEquals(0, configService.insertConfig(config));

        verifyNoInteractions(redisCache, dataChangeAuditService);
    }

    @Test
    @DisplayName("修改参数：键名变化时删除旧缓存、写新缓存并记录差异")
    void updateConfig_keyChangeEvictsOldAndCachesNew()
    {
        SysConfig oldConfig = config(10L, "测试配置", "sys.test.old", "old", "N");
        SysConfig newConfig = config(10L, "测试配置", "sys.test.new", "new", "N");
        when(configMapper.selectConfigById(10L)).thenReturn(oldConfig);
        when(configMapper.updateConfig(newConfig)).thenReturn(1);

        assertEquals(1, configService.updateConfig(newConfig));

        InOrder order = inOrder(redisCache, configMapper, dataChangeAuditService);
        order.verify(configMapper).selectConfigById(10L);
        order.verify(redisCache).deleteObject(cacheKey("sys.test.old"));
        order.verify(configMapper).updateConfig(newConfig);
        order.verify(redisCache).setCacheObject(cacheKey("sys.test.new"), "new",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
        order.verify(dataChangeAuditService).recordDiff(eq("sys_config"), eq("参数配置"), eq("10"), any());
    }

    @Test
    @DisplayName("修改参数：键名不变时不删除旧缓存")
    void updateConfig_sameKeyDoesNotEvict()
    {
        SysConfig oldConfig = config(10L, "测试配置", "sys.test.key", "old", "N");
        SysConfig newConfig = config(10L, "测试配置", "sys.test.key", "new", "N");
        when(configMapper.selectConfigById(10L)).thenReturn(oldConfig);
        when(configMapper.updateConfig(newConfig)).thenReturn(1);

        assertEquals(1, configService.updateConfig(newConfig));

        verify(redisCache, never()).deleteObject(anyString());
        verify(redisCache).setCacheObject(cacheKey("sys.test.key"), "new",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
    }

    @Test
    @DisplayName("修改参数：记录不存在时明确失败，不产生缓存或审计副作用")
    void updateConfig_missingRecordIsRejected()
    {
        SysConfig config = config(404L, "不存在", "sys.test.missing", "value", "N");
        when(configMapper.selectConfigById(404L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> configService.updateConfig(config));

        assertTrue(ex.getMessage().contains("不存在"));
        verify(configMapper, never()).updateConfig(any());
        verifyNoInteractions(redisCache, dataChangeAuditService);
    }

    @Test
    @DisplayName("删除参数：内置参数拒绝删除且不清缓存")
    void deleteConfig_builtInIsRejected()
    {
        SysConfig builtIn = config(10L, "内置参数", "sys.test.builtin", "value", "Y");
        when(configMapper.selectConfig(any())).thenReturn(builtIn);
        try
        {
            assertThrows(ServiceException.class, () -> configService.deleteConfigByIds(new Long[] { 10L }));
        }
        finally
        {
            verify(configMapper, never()).deleteConfigById(any());
            verifyNoInteractions(redisCache, dataChangeAuditService);
        }
    }

    @Test
    @DisplayName("删除参数：自定义参数删除后清缓存并记录删除审计")
    void deleteConfig_customDeletesEvictsAndAudits()
    {
        SysConfig custom = config(10L, "自定义参数", "sys.test.custom", "value", "N");
        when(configMapper.selectConfig(any())).thenReturn(custom);

        configService.deleteConfigByIds(new Long[] { 10L });

        verify(configMapper).deleteConfigById(10L);
        verify(redisCache).deleteObject(cacheKey("sys.test.custom"));
        verify(dataChangeAuditService).recordDiff(eq("sys_config"), eq("参数配置"), eq("10"), any());
    }

    @Test
    @DisplayName("加载参数缓存：逐条写入带过期时间的缓存")
    void loadingConfigCache_cachesEveryConfig()
    {
        when(configMapper.selectConfigList(any())).thenReturn(List.of(
                config(1L, "参数一", "sys.test.one", "1", "N"),
                config(2L, "参数二", "sys.test.two", "2", "N")));

        configService.loadingConfigCache();

        verify(redisCache).setCacheObject(cacheKey("sys.test.one"), "1",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
        verify(redisCache).setCacheObject(cacheKey("sys.test.two"), "2",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
    }

    @Test
    @DisplayName("清空参数缓存：按通配键删除匹配集合")
    void clearConfigCache_deletesMatchingKeys()
    {
        Collection<String> keys = List.of(cacheKey("sys.test.one"), cacheKey("sys.test.two"));
        when(redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "*")).thenReturn(keys);

        configService.clearConfigCache();

        verify(redisCache).deleteObject(keys);
    }

    @Test
    @DisplayName("重置参数缓存：先清空再重新加载")
    void resetConfigCache_clearsThenLoads()
    {
        Collection<String> keys = List.of(cacheKey("sys.test.old"));
        when(redisCache.keys(CacheConstants.SYS_CONFIG_KEY + "*")).thenReturn(keys);
        when(configMapper.selectConfigList(any())).thenReturn(List.of(
                config(1L, "参数一", "sys.test.one", "1", "N")));

        configService.resetConfigCache();

        InOrder order = inOrder(redisCache, configMapper);
        order.verify(redisCache).keys(CacheConstants.SYS_CONFIG_KEY + "*");
        order.verify(redisCache).deleteObject(keys);
        order.verify(configMapper).selectConfigList(any());
        order.verify(redisCache).setCacheObject(cacheKey("sys.test.one"), "1",
                CacheConstants.SYS_CONFIG_CACHE_EXPIRATION, TimeUnit.MINUTES);
    }

    @Test
    @DisplayName("参数键唯一性：同 ID 可修改，不同 ID 或新记录冲突均判重")
    void checkConfigKeyUnique_distinguishesSameAndDifferentConfig()
    {
        SysConfig current = config(2L, "测试配置", "sys.test.key", "value", "N");
        when(configMapper.checkConfigKeyUnique("sys.test.key"))
                .thenReturn(null, config(2L, "测试配置", "sys.test.key", "value", "N"),
                        config(3L, "测试配置", "sys.test.key", "value", "N"), null);

        assertTrue(configService.checkConfigKeyUnique(current));
        assertTrue(configService.checkConfigKeyUnique(current));
        assertFalse(configService.checkConfigKeyUnique(current));
        assertTrue(configService.checkConfigKeyUnique(config(null, "测试配置", "sys.test.key", "value", "N")));
    }

    private static SysConfig config(Long id, String name, String key, String value, String type)
    {
        SysConfig config = new SysConfig();
        config.setConfigId(id);
        config.setConfigName(name);
        config.setConfigKey(key);
        config.setConfigValue(value);
        config.setConfigType(type);
        return config;
    }

    private static String cacheKey(String key)
    {
        return CacheConstants.SYS_CONFIG_KEY + key;
    }
}
