package com.yu.common.utils.ip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.constant.Constants;
import com.yu.common.utils.http.HttpUtils;

/**
 * IP 归属地查询测试：内网短路、开关关闭、响应体为空/非法/正常及查询异常降级。
 */
class AddressUtilsTest
{
    @Test
    @DisplayName("内网 IP 不发起查询，直接返回内网标记")
    void internalIpShortCircuits()
    {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class))
        {
            ipUtils.when(() -> IpUtils.internalIp("10.0.0.1")).thenReturn(true);
            assertEquals("内网IP", AddressUtils.getRealAddressByIP("10.0.0.1"));
        }
    }

    @Test
    @DisplayName("地址查询开关关闭时返回未知地址")
    void disabledConfigReturnsUnknown()
    {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
                MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class))
        {
            ipUtils.when(() -> IpUtils.internalIp("8.8.8.8")).thenReturn(false);
            config.when(RuoYiConfig::isAddressEnabled).thenReturn(false);
            assertEquals(AddressUtils.UNKNOWN, AddressUtils.getRealAddressByIP("8.8.8.8"));
        }
    }

    @Test
    @DisplayName("开关打开且返回有效 JSON 时拼接省 市")
    void resolvesRegionAndCity()
    {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
                MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class);
                MockedStatic<HttpUtils> http = mockStatic(HttpUtils.class))
        {
            ipUtils.when(() -> IpUtils.internalIp("8.8.8.8")).thenReturn(false);
            config.when(RuoYiConfig::isAddressEnabled).thenReturn(true);
            http.when(() -> HttpUtils.sendGet(eq(AddressUtils.IP_URL), eq("ip=8.8.8.8&json=true"),
                    eq(Constants.GBK))).thenReturn("{\"pro\":\"广东省\",\"city\":\"广州市\"}");

            assertEquals("广东省 广州市", AddressUtils.getRealAddressByIP("8.8.8.8"));
        }
    }

    @Test
    @DisplayName("开关打开但响应为空或抛异常时统一降级为未知地址")
    void emptyOrErrorResponseFallsBackToUnknown()
    {
        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
                MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class);
                MockedStatic<HttpUtils> http = mockStatic(HttpUtils.class))
        {
            ipUtils.when(() -> IpUtils.internalIp("8.8.4.4")).thenReturn(false);
            config.when(RuoYiConfig::isAddressEnabled).thenReturn(true);
            http.when(() -> HttpUtils.sendGet(anyString(), anyString(), anyString())).thenReturn("");

            assertEquals(AddressUtils.UNKNOWN, AddressUtils.getRealAddressByIP("8.8.4.4"));
        }

        try (MockedStatic<IpUtils> ipUtils = mockStatic(IpUtils.class);
                MockedStatic<RuoYiConfig> config = mockStatic(RuoYiConfig.class);
                MockedStatic<HttpUtils> http = mockStatic(HttpUtils.class))
        {
            ipUtils.when(() -> IpUtils.internalIp("8.8.4.4")).thenReturn(false);
            config.when(RuoYiConfig::isAddressEnabled).thenReturn(true);
            http.when(() -> HttpUtils.sendGet(anyString(), anyString(), anyString()))
                    .thenThrow(new RuntimeException("network down"));

            assertEquals(AddressUtils.UNKNOWN, AddressUtils.getRealAddressByIP("8.8.4.4"));
        }
    }
}
