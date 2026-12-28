package com.yu.dis.arbitration;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.dis.service.impl.DisSourcePriorityServiceImpl;

/**
 * 主数据优先级启动加载器测试：正常重载与异常回落不影响启动。
 */
@ExtendWith(MockitoExtension.class)
class MasterDataPolicyInitializerTest
{
    @Mock
    private DisSourcePriorityServiceImpl disSourcePriorityService;

    @InjectMocks
    private MasterDataPolicyInitializer initializer;

    @Test
    @DisplayName("启动加载：委托服务重载优先级配置")
    void runDelegatesReload()
    {
        initializer.run(mock(org.springframework.boot.ApplicationArguments.class));
        verify(disSourcePriorityService).reloadPolicy();
    }

    @Test
    @DisplayName("启动加载：重载异常被吞掉并记警告，不阻断应用启动")
    void runSwallowsException()
    {
        doThrow(new RuntimeException("table missing")).when(disSourcePriorityService).reloadPolicy();

        initializer.run(null);

        verify(disSourcePriorityService).reloadPolicy();
    }
}
