package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

import com.yu.common.utils.log.MdcUtils;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.bean.FieldChange;
import com.yu.common.utils.ip.IpUtils;
import com.yu.system.domain.DataChangeAudit;
import com.yu.system.mapper.DataChangeAuditMapper;

/**
 * 字段级变更流水测试：空差异短路、审计上下文回退与字段标签兜底。
 */
@ExtendWith(MockitoExtension.class)
class DataChangeAuditServiceImplTest
{
    @Mock
    private DataChangeAuditMapper dataChangeAuditMapper;

    @InjectMocks
    private DataChangeAuditServiceImpl service;

    @Test
    @DisplayName("空差异不触发操作人解析与流水写入")
    void recordDiff_emptyChangesAreIgnored()
    {
        service.recordDiff("student", "学生", "1", null);
        service.recordDiff("student", "学生", "1", List.of());
        verifyNoInteractions(dataChangeAuditMapper);
    }

    @Test
    @DisplayName("无登录上下文时操作人回退 system，字段标签缺省回退字段名")
    void recordDiff_withoutSecurityContext()
    {
        service.recordDiff("student", "学生", "1",
                List.of(new FieldChange("phone", " ", "138****8000", "139****9000")));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DataChangeAudit>> captor = ArgumentCaptor.forClass(List.class);
        verify(dataChangeAuditMapper).batchInsertDataChangeAudit(captor.capture());
        DataChangeAudit row = captor.getValue().get(0);
        assertEquals("student", row.getEntityType());
        assertEquals("学生", row.getEntityTypeLabel());
        assertEquals("1", row.getBizId());
        assertEquals("phone", row.getFieldName());
        assertEquals("phone", row.getFieldLabel());
        assertEquals("system", row.getOperName());
        assertNull(row.getOperIp());
        assertNotNull(row.getChangeTime());
    }

    @Test
    @DisplayName("有登录上下文时保留操作人、IP 与 MDC traceId")
    void recordDiff_withSecurityContext()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
                MockedStatic<IpUtils> ip = mockStatic(IpUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("admin");
            ip.when(IpUtils::getIpAddr).thenReturn("127.0.0.1");
            MDC.put(MdcUtils.TRACE_ID, "trace-1");

            service.recordDiff("student", "学生", "1",
                    List.of(new FieldChange("phone", "手机号", "138****8000", "139****9000")));

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<DataChangeAudit>> captor = ArgumentCaptor.forClass(List.class);
            verify(dataChangeAuditMapper).batchInsertDataChangeAudit(captor.capture());
            DataChangeAudit row = captor.getValue().get(0);
            assertEquals("手机号", row.getFieldLabel());
            assertEquals("admin", row.getOperName());
            assertEquals("127.0.0.1", row.getOperIp());
            assertEquals("trace-1", row.getTraceId());
        }
        finally
        {
            MDC.remove(MdcUtils.TRACE_ID);
        }
    }

    @Test
    @DisplayName("审计列表与业务维度查询委托 Mapper")
    void queries_delegate()
    {
        List<DataChangeAudit> rows = List.of(new DataChangeAudit());
        when(dataChangeAuditMapper.selectDataChangeAuditList(any())).thenReturn(rows);
        when(dataChangeAuditMapper.selectByBiz("student", "1")).thenReturn(rows);

        assertEquals(rows, service.selectDataChangeAuditList(new DataChangeAudit()));
        assertEquals(rows, service.selectByBiz("student", "1"));
    }
}
