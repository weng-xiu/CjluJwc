package com.yu.framework.web.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import com.yu.framework.web.domain.server.SysFile;
import com.yu.common.utils.ip.IpUtils;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.CentralProcessor.TickType;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.FileSystem;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;
import oshi.util.Util;

/**
 * 服务器监控信息组装测试（G5 覆盖率爬坡 · V8.18 · yu-framework）。
 *
 * <p>用 Mockito 拦截 OSHI 的 {@link SystemInfo} 构造与静态休眠/主机信息，验证 CPU、内存、
 * JVM、系统与磁盘字段的组装口径，以及文件大小换算分支；不依赖真实机器指标。</p>
 */
class ServerTest
{
    private MockedStatic<Util> util;

    private MockedStatic<IpUtils> ip;

    @BeforeEach
    void setUp()
    {
        util = mockStatic(Util.class);
        ip = mockStatic(IpUtils.class);
        ip.when(IpUtils::getHostName).thenReturn("host-1");
        ip.when(IpUtils::getHostIp).thenReturn("10.0.0.1");
    }

    @AfterEach
    void tearDown()
    {
        ip.close();
        util.close();
    }

    @Test
    @DisplayName("copyTo：按 OSHI 指标组装 CPU/内存/JVM/系统/磁盘信息")
    void copyToAssemblesServerMetrics() throws Exception
    {
        HardwareAbstractionLayer hal = mock(HardwareAbstractionLayer.class);
        CentralProcessor processor = mock(CentralProcessor.class);
        GlobalMemory memory = mock(GlobalMemory.class);
        OperatingSystem os = mock(OperatingSystem.class);
        FileSystem fileSystem = mock(FileSystem.class);
        OSFileStore store = mock(OSFileStore.class);
        when(hal.getProcessor()).thenReturn(processor);
        when(hal.getMemory()).thenReturn(memory);
        when(os.getFileSystem()).thenReturn(fileSystem);
        when(fileSystem.getFileStores()).thenReturn(List.of(store));

        long[] firstTicks = new long[TickType.values().length];
        long[] ticks = new long[TickType.values().length];
        ticks[TickType.NICE.getIndex()] = 1;
        ticks[TickType.IRQ.getIndex()] = 2;
        ticks[TickType.SOFTIRQ.getIndex()] = 3;
        ticks[TickType.STEAL.getIndex()] = 4;
        ticks[TickType.SYSTEM.getIndex()] = 5;
        ticks[TickType.USER.getIndex()] = 6;
        ticks[TickType.IOWAIT.getIndex()] = 7;
        ticks[TickType.IDLE.getIndex()] = 8;
        when(processor.getSystemCpuLoadTicks()).thenReturn(firstTicks, ticks);
        when(processor.getLogicalProcessorCount()).thenReturn(8);

        long gb = 1024L * 1024L * 1024L;
        when(memory.getTotal()).thenReturn(16 * gb);
        when(memory.getAvailable()).thenReturn(6 * gb);
        when(store.getMount()).thenReturn("/");
        when(store.getType()).thenReturn("ext4");
        when(store.getName()).thenReturn("sda1");
        when(store.getTotalSpace()).thenReturn(40 * gb);
        when(store.getUsableSpace()).thenReturn(10 * gb);

        Server server = new Server();
        try (MockedConstruction<SystemInfo> construction = mockConstruction(SystemInfo.class, (si, context) ->
        {
            when(si.getHardware()).thenReturn(hal);
            when(si.getOperatingSystem()).thenReturn(os);
        }))
        {
            server.copyTo();
            assertEquals(1, construction.constructed().size());
        }

        assertEquals(8, server.getCpu().getCpuNum());
        assertEquals(3600.0D, server.getCpu().getTotal(), 0.001D);
        assertEquals(13.89D, server.getCpu().getSys(), 0.01D);
        assertEquals(16.67D, server.getCpu().getUsed(), 0.01D);
        assertEquals(19.44D, server.getCpu().getWait(), 0.01D);
        assertEquals(22.22D, server.getCpu().getFree(), 0.01D);

        assertEquals(16.0D, server.getMem().getTotal(), 0.001D);
        assertEquals(10.0D, server.getMem().getUsed(), 0.001D);
        assertEquals(6.0D, server.getMem().getFree(), 0.001D);
        assertEquals(62.5D, server.getMem().getUsage(), 0.01D);

        assertTrue(server.getJvm().getTotal() > 0);
        assertTrue(server.getJvm().getMax() > 0);
        assertNotNull(server.getJvm().getVersion());
        assertNotNull(server.getJvm().getHome());
        assertNotNull(server.getJvm().getName());
        assertNotNull(server.getJvm().getStartTime());
        assertNotNull(server.getJvm().getRunTime());
        assertNotNull(server.getJvm().getInputArgs());

        assertEquals("host-1", server.getSys().getComputerName());
        assertEquals("10.0.0.1", server.getSys().getComputerIp());
        assertEquals(System.getProperty("os.name"), server.getSys().getOsName());
        assertEquals(System.getProperty("os.arch"), server.getSys().getOsArch());
        assertEquals(System.getProperty("user.dir"), server.getSys().getUserDir());

        assertEquals(1, server.getSysFiles().size());
        SysFile sysFile = server.getSysFiles().get(0);
        assertEquals("/", sysFile.getDirName());
        assertEquals("ext4", sysFile.getSysTypeName());
        assertEquals("sda1", sysFile.getTypeName());
        assertEquals(server.convertFileSize(40 * gb), sysFile.getTotal());
        assertEquals(server.convertFileSize(10 * gb), sysFile.getFree());
        assertEquals(server.convertFileSize(30 * gb), sysFile.getUsed());
        assertEquals(75.0D, sysFile.getUsage(), 0.01D);
    }

    @Test
    @DisplayName("convertFileSize：B/KB/MB/GB 四档及超过 100 取整口径")
    void convertFileSizeCoversAllBranches()
    {
        Server server = new Server();
        long kb = 1024L;
        long mb = kb * 1024L;
        long gb = mb * 1024L;

        assertEquals("0 B", server.convertFileSize(0));
        assertEquals("512 B", server.convertFileSize(512));
        assertEquals("2.0 KB", server.convertFileSize(2 * kb));
        assertEquals("200 KB", server.convertFileSize(200 * kb));
        assertEquals("2.0 MB", server.convertFileSize(2 * mb));
        assertEquals("200 MB", server.convertFileSize(200 * mb));
        assertEquals("2.0 GB", server.convertFileSize(2 * gb));
    }
}
