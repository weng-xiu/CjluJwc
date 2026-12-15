package com.yu.system.facade;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.service.impl.SysPrintServiceImpl;

/**
 * 系统域凭证与打印门面（A-2）：只验证逐方法原样委托。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SystemPrintFacadeImplTest
{
    @Mock
    private SysPrintServiceImpl sysPrintServiceImpl;

    @InjectMocks
    private SystemPrintFacadeImpl facade;

    @Test
    @DisplayName("SysPrintServiceImpl 方法原样委托")
    void delegates_SysPrintServiceImpl()
    {
        facade.batchIssue(null, 0L);
        verify(sysPrintServiceImpl).batchIssue(null, 0L);

        facade.issue(null, 0L, 0L, null);
        verify(sysPrintServiceImpl).issue(null, 0L, 0L, null);

        facade.issue(null, 0L, 0L, null, false);
        verify(sysPrintServiceImpl).issue(null, 0L, 0L, null, false);

        facade.render(null, 0L, 0L);
        verify(sysPrintServiceImpl).render(null, 0L, 0L);

        facade.render(null, 0L, 0L, false);
        verify(sysPrintServiceImpl).render(null, 0L, 0L, false);

        facade.renderByRecord(0L);
        verify(sysPrintServiceImpl).renderByRecord(0L);

        facade.revokeRecord(0L);
        verify(sysPrintServiceImpl).revokeRecord(0L);

        facade.selectRecordById(0L);
        verify(sysPrintServiceImpl).selectRecordById(0L);

        facade.selectRecordList(null);
        verify(sysPrintServiceImpl).selectRecordList(null);

        facade.deleteTemplateByIds((Long[]) null);
        verify(sysPrintServiceImpl).deleteTemplateByIds((Long[]) null);

        facade.insertTemplate(null);
        verify(sysPrintServiceImpl).insertTemplate(null);

        facade.previewTemplate(0L);
        verify(sysPrintServiceImpl).previewTemplate(0L);

        facade.selectTemplateById(0L);
        verify(sysPrintServiceImpl).selectTemplateById(0L);

        facade.selectTemplateList(null);
        verify(sysPrintServiceImpl).selectTemplateList(null);

        facade.updateTemplate(null);
        verify(sysPrintServiceImpl).updateTemplate(null);

        facade.verify(null, null);
        verify(sysPrintServiceImpl).verify(null, null);
    }
}
