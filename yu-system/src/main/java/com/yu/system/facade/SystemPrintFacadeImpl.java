package com.yu.system.facade;

import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysPrintTemplate;
import com.yu.system.service.impl.SysPrintServiceImpl;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 系统域凭证与打印门面（A-2）实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemPrintFacadeImpl implements SystemPrintFacade
{
    @Autowired
    private SysPrintServiceImpl sysPrintServiceImpl;

    @Override
    public Map<String, Object> batchIssue(String bizType, Long scopeId)
    {
        return sysPrintServiceImpl.batchIssue(bizType, scopeId);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel)
    {
        return sysPrintServiceImpl.issue(bizType, bizId, semesterId, channel);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel, boolean enforceOwner)
    {
        return sysPrintServiceImpl.issue(bizType, bizId, semesterId, channel, enforceOwner);
    }

    @Override
    public String render(String bizType, Long bizId, Long semesterId)
    {
        return sysPrintServiceImpl.render(bizType, bizId, semesterId);
    }

    @Override
    public String render(String bizType, Long bizId, Long semesterId, boolean enforceOwner)
    {
        return sysPrintServiceImpl.render(bizType, bizId, semesterId, enforceOwner);
    }

    @Override
    public String renderByRecord(Long recordId)
    {
        return sysPrintServiceImpl.renderByRecord(recordId);
    }

    @Override
    public int revokeRecord(Long recordId)
    {
        return sysPrintServiceImpl.revokeRecord(recordId);
    }

    @Override
    public SysPrintRecord selectRecordById(Long recordId)
    {
        return sysPrintServiceImpl.selectRecordById(recordId);
    }

    @Override
    public List<SysPrintRecord> selectRecordList(SysPrintRecord sysPrintRecord)
    {
        return sysPrintServiceImpl.selectRecordList(sysPrintRecord);
    }

    @Override
    public int deleteTemplateByIds(Long[] templateIds)
    {
        return sysPrintServiceImpl.deleteTemplateByIds(templateIds);
    }

    @Override
    public int insertTemplate(SysPrintTemplate sysPrintTemplate)
    {
        return sysPrintServiceImpl.insertTemplate(sysPrintTemplate);
    }

    @Override
    public String previewTemplate(Long templateId)
    {
        return sysPrintServiceImpl.previewTemplate(templateId);
    }

    @Override
    public SysPrintTemplate selectTemplateById(Long templateId)
    {
        return sysPrintServiceImpl.selectTemplateById(templateId);
    }

    @Override
    public List<SysPrintTemplate> selectTemplateList(SysPrintTemplate sysPrintTemplate)
    {
        return sysPrintServiceImpl.selectTemplateList(sysPrintTemplate);
    }

    @Override
    public int updateTemplate(SysPrintTemplate sysPrintTemplate)
    {
        return sysPrintServiceImpl.updateTemplate(sysPrintTemplate);
    }

    @Override
    public Map<String, Object> verify(String serialNo, String verifyCode)
    {
        return sysPrintServiceImpl.verify(serialNo, verifyCode);
    }
}
