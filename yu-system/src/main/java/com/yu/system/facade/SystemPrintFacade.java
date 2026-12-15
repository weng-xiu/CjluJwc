package com.yu.system.facade;

import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysPrintTemplate;
import java.util.List;
import java.util.Map;

/**
 * 系统域凭证与打印门面（A-2）。
 *
 * <p>管理端只通过本门面使用凭证发放、渲染、核验与打印模板能力，不再直接依赖 system 服务实现。</p>
 *
 * @author cjlu
 */
public interface SystemPrintFacade
{
    /** 委托 {@code SysPrintServiceImpl#batchIssue}。 */
    Map<String, Object> batchIssue(String bizType, Long scopeId);

    /** 委托 {@code SysPrintServiceImpl#issue}。 */
    String issue(String bizType, Long bizId, Long semesterId, String channel);

    /** 委托 {@code SysPrintServiceImpl#issue}。 */
    String issue(String bizType, Long bizId, Long semesterId, String channel, boolean enforceOwner);

    /** 委托 {@code SysPrintServiceImpl#render}。 */
    String render(String bizType, Long bizId, Long semesterId);

    /** 委托 {@code SysPrintServiceImpl#render}。 */
    String render(String bizType, Long bizId, Long semesterId, boolean enforceOwner);

    /** 委托 {@code SysPrintServiceImpl#renderByRecord}。 */
    String renderByRecord(Long recordId);

    /** 委托 {@code SysPrintServiceImpl#revokeRecord}。 */
    int revokeRecord(Long recordId);

    /** 委托 {@code SysPrintServiceImpl#selectRecordById}。 */
    SysPrintRecord selectRecordById(Long recordId);

    /** 委托 {@code SysPrintServiceImpl#selectRecordList}。 */
    List<SysPrintRecord> selectRecordList(SysPrintRecord sysPrintRecord);

    /** 委托 {@code SysPrintServiceImpl#deleteTemplateByIds}。 */
    int deleteTemplateByIds(Long[] templateIds);

    /** 委托 {@code SysPrintServiceImpl#insertTemplate}。 */
    int insertTemplate(SysPrintTemplate sysPrintTemplate);

    /** 委托 {@code SysPrintServiceImpl#previewTemplate}。 */
    String previewTemplate(Long templateId);

    /** 委托 {@code SysPrintServiceImpl#selectTemplateById}。 */
    SysPrintTemplate selectTemplateById(Long templateId);

    /** 委托 {@code SysPrintServiceImpl#selectTemplateList}。 */
    List<SysPrintTemplate> selectTemplateList(SysPrintTemplate sysPrintTemplate);

    /** 委托 {@code SysPrintServiceImpl#updateTemplate}。 */
    int updateTemplate(SysPrintTemplate sysPrintTemplate);

    /** 委托 {@code SysPrintServiceImpl#verify}。 */
    Map<String, Object> verify(String serialNo, String verifyCode);
}
