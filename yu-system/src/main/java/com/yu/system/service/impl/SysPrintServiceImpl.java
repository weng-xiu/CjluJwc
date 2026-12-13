package com.yu.system.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysPrintTemplate;
import com.yu.system.mapper.SysPrintDataMapper;
import com.yu.system.mapper.SysPrintRecordMapper;
import com.yu.system.mapper.SysPrintTemplateMapper;
import com.yu.system.service.ISysPrintService;
import com.yu.system.service.ISysConfigService;

/**
 * 打印与电子凭证Service实现（P4）
 *
 * 渲染链路：SysPrintDataMapper 装配数据模型 → 全量 HTML 转义（防模板注入）
 * → Velocity 字符串模板渲染 → 可选生成电子凭证（快照 + SHA256 + 验证码落库）。
 *
 * @author yu
 * @date 2026-09-25
 */
@Service
public class SysPrintServiceImpl implements ISysPrintService
{
    private static final Logger log = LoggerFactory.getLogger(SysPrintServiceImpl.class);

    /** 凭证业务类型（保持公开常量以兼容调用方） */
    public static final String BIZ_GRADE = PrintBizTypes.GRADE;
    public static final String BIZ_SCHEDULE = PrintBizTypes.SCHEDULE;
    public static final String BIZ_CERTIFICATE = PrintBizTypes.CERTIFICATE;
    public static final String BIZ_EXAM_TICKET = PrintBizTypes.EXAM_TICKET;
    public static final String BIZ_INVIGILATION = PrintBizTypes.INVIGILATION;

    private static final String DEFAULT_SCHOOL = "长江大学";

    @Autowired
    private SysPrintTemplateMapper sysPrintTemplateMapper;

    @Autowired
    private SysPrintRecordMapper sysPrintRecordMapper;

    @Autowired
    private SysPrintDataMapper sysPrintDataMapper;

    @Autowired
    private ISysConfigService sysConfigService;

    // ================= 模板管理 =================

    @Override
    public SysPrintTemplate selectTemplateById(Long templateId)
    {
        return sysPrintTemplateMapper.selectSysPrintTemplateByTemplateId(templateId);
    }

    @Override
    public List<SysPrintTemplate> selectTemplateList(SysPrintTemplate sysPrintTemplate)
    {
        return sysPrintTemplateMapper.selectSysPrintTemplateList(sysPrintTemplate);
    }

    @Override
    public int insertTemplate(SysPrintTemplate sysPrintTemplate)
    {
        sysPrintTemplate.setCreateTime(new Date());
        return sysPrintTemplateMapper.insertSysPrintTemplate(sysPrintTemplate);
    }

    @Override
    public int updateTemplate(SysPrintTemplate sysPrintTemplate)
    {
        sysPrintTemplate.setUpdateTime(new Date());
        return sysPrintTemplateMapper.updateSysPrintTemplate(sysPrintTemplate);
    }

    @Override
    public int deleteTemplateByIds(Long[] templateIds)
    {
        return sysPrintTemplateMapper.deleteSysPrintTemplateByTemplateIds(templateIds);
    }

    @Override
    public String previewTemplate(Long templateId)
    {
        SysPrintTemplate template = sysPrintTemplateMapper.selectSysPrintTemplateByTemplateId(templateId);
        if (template == null || StringUtils.isEmpty(template.getContent()))
        {
            throw new ServiceException("模板不存在或内容为空");
        }
        return doRender(template,
                PrintPreviewModelFactory.build(template.getBizType(), schoolName()));
    }

    // ================= 凭证渲染与发放 =================

    @Override
    public String render(String bizType, Long bizId, Long semesterId)
    {
        return render(bizType, bizId, semesterId, false);
    }

    @Override
    public String render(String bizType, Long bizId, Long semesterId, boolean enforceOwner)
    {
        checkOwner(enforceOwner, bizType, bizId);
        SysPrintTemplate template = requireTemplate(bizType);
        Map<String, Object> model = PrintModelAssembler.assemble(sysPrintDataMapper, sysConfigService, bizType,
                bizId, semesterId);
        return doRender(template, model);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel)
    {
        return issue(bizType, bizId, semesterId, channel, false);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel, boolean enforceOwner)
    {
        checkOwner(enforceOwner, bizType, bizId);
        SysPrintTemplate template = requireTemplate(bizType);
        Map<String, Object> model = PrintModelAssembler.assemble(sysPrintDataMapper, sysConfigService, bizType,
                bizId, semesterId);
        SysPrintRecord record = PrintRecordFactory.newRecord(bizType, bizId, semesterId, template, model, channel,
                sysPrintDataMapper);
        // 验证码/编号写入模型后再渲染，凭证版与预览版的差异在页脚验真信息
        Map<String, Object> ctx = PrintRenderUtils.escapeModel(model);
        ctx.put("serialNo", record.getSerialNo());
        ctx.put("verifyCode", record.getVerifyCode());
        ctx.put("verifyTip", "验真：" + record.getSerialNo() + " / " + record.getVerifyCode());
        String html = PrintRenderUtils.renderHtml(template.getContent(), ctx);
        record.setSnapshot(PrintRenderUtils.toJson(PrintRenderUtils.canonical(model)));
        record.setDataHash(PrintRenderUtils.sha256(record.getSnapshot()));
        sysPrintRecordMapper.insertSysPrintRecord(record);
        return html;
    }

    @Override
    public Map<String, Object> batchIssue(String bizType, Long scopeId)
    {
        if (!BIZ_GRADE.equals(bizType) && !BIZ_EXAM_TICKET.equals(bizType))
        {
            throw new ServiceException("仅成绩证明单与准考证支持批量发放");
        }
        SysPrintTemplate template = requireTemplate(bizType);
        List<Long> bizIds = BIZ_GRADE.equals(bizType)
                ? sysPrintDataMapper.selectTranscriptStudentIds(scopeId)
                : sysPrintDataMapper.selectExamSeatIds(scopeId);
        int issued = 0;
        List<String> failed = new ArrayList<>();
        for (Long bizId : bizIds)
        {
            try
            {
                issue(bizType, bizId, BIZ_GRADE.equals(bizType) ? scopeId : null, "0");
                issued++;
            }
            catch (Exception e)
            {
                log.warn("批量发放凭证失败 bizType={} bizId={}: {}", bizType, bizId, e.getMessage());
                failed.add(BIZ_GRADE.equals(bizType) ? String.valueOf(bizId) + "：" + e.getMessage() : "座位" + bizId + "：" + e.getMessage());
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("total", bizIds.size());
        result.put("issued", issued);
        result.put("failed", failed.size());
        result.put("failDetails", failed);
        return result;
    }

    @Override
    public List<SysPrintRecord> selectRecordList(SysPrintRecord sysPrintRecord)
    {
        return sysPrintRecordMapper.selectSysPrintRecordList(sysPrintRecord);
    }

    @Override
    public SysPrintRecord selectRecordById(Long recordId)
    {
        return sysPrintRecordMapper.selectSysPrintRecordByRecordId(recordId);
    }

    @Override
    public String renderByRecord(Long recordId)
    {
        SysPrintRecord record = sysPrintRecordMapper.selectSysPrintRecordByRecordId(recordId);
        if (record == null)
        {
            throw new ServiceException("凭证不存在");
        }
        SysPrintTemplate template = null;
        if (StringUtils.isNotEmpty(record.getTemplateCode()))
        {
            SysPrintTemplate q = new SysPrintTemplate();
            q.setTemplateCode(record.getTemplateCode());
            List<SysPrintTemplate> list = sysPrintTemplateMapper.selectSysPrintTemplateList(q);
            template = list.isEmpty() ? null : list.get(0);
        }
        if (template == null)
        {
            template = requireTemplate(record.getBizType());
        }
        Map<String, Object> model = PrintModelAssembler.assemble(sysPrintDataMapper, sysConfigService,
                record.getBizType(), record.getBizId(),
                PrintRenderUtils.semesterIdOf(record.getSnapshot(), record.getRecordId()));
        Map<String, Object> ctx = PrintRenderUtils.escapeModel(model);
        ctx.put("serialNo", record.getSerialNo());
        ctx.put("verifyCode", record.getVerifyCode());
        ctx.put("verifyTip", "验真：" + record.getSerialNo() + " / " + record.getVerifyCode());
        return PrintRenderUtils.renderHtml(template.getContent(), ctx);
    }

    @Override
    public int revokeRecord(Long recordId)
    {
        return sysPrintRecordMapper.revokeByRecordId(recordId);
    }

    @Override
    public Map<String, Object> verify(String serialNo, String verifyCode)
    {
        Map<String, Object> result = new HashMap<>();
        if (StringUtils.isEmpty(serialNo) || StringUtils.isEmpty(verifyCode))
        {
            throw new ServiceException("凭证编号与验证码不能为空");
        }
        SysPrintRecord record = sysPrintRecordMapper.selectBySerialNo(serialNo.trim());
        result.put("serialNo", serialNo.trim());
        if (record == null || !record.getVerifyCode().equalsIgnoreCase(verifyCode.trim()))
        {
            result.put("valid", false);
            result.put("message", "凭证编号或验证码错误，未查询到发放记录");
            return result;
        }
        result.put("bizType", record.getBizType());
        result.put("bizTypeName", PrintBizTypes.labelOf(record.getBizType()));
        result.put("title", record.getTitle());
        result.put("issueTime", record.getIssueTime());
        result.put("issueBy", record.getIssueBy());
        // 脱敏展示：姓名 + 编号，不返回完整快照
        result.put("receiveName", PrintRenderUtils.maskName(record.getReceiveName()));
        if ("1".equals(record.getStatus()))
        {
            result.put("valid", false);
            result.put("message", "该凭证已作废");
            return result;
        }
        boolean intact = record.getDataHash() != null
                && record.getDataHash().equals(PrintRenderUtils.sha256(record.getSnapshot()));
        result.put("valid", intact);
        result.put("message", intact ? "凭证真实有效，数据未被篡改" : "凭证数据与发放时快照不一致，请联系教务处核实");
        return result;
    }

    @Override
    public Long selectStudentIdByUserId(Long userId)
    {
        return sysPrintDataMapper.selectStudentIdByUserId(userId);
    }

    @Override
    public List<Map<String, Object>> selectMySeats(Long userId)
    {
        return sysPrintDataMapper.selectStudentSeatList(userId);
    }

    @Override
    public List<Map<String, Object>> selectMyInvigilations(Long userId)
    {
        return sysPrintDataMapper.selectTeacherInvigilationList(userId);
    }
    // ================= 数据装配 =================

    private SysPrintTemplate requireTemplate(String bizType)
    {
        if (!PrintBizTypes.supports(bizType))
        {
            throw new ServiceException("不支持的凭证类型：" + bizType);
        }
        SysPrintTemplate template = sysPrintTemplateMapper.selectEnabledByBizType(bizType);
        if (template == null || StringUtils.isEmpty(template.getContent()))
        {
            throw new ServiceException("未配置启用的" + PrintBizTypes.labelOf(bizType) + "打印模板，请先到打印模板管理页维护");
        }
        return template;
    }

    /**
     * 门户越权防护：非管理员（无凭证管理权限）时，凭证业务主键必须归属当前登录用户
     */
    private void checkOwner(boolean enforceOwner, String bizType, Long bizId)
    {
        if (!enforceOwner)
        {
            return;
        }
        Long currentUserId = SecurityUtils.getUserId();
        if (SecurityUtils.isAdmin(currentUserId))
        {
            return;
        }
        Long ownerId;
        switch (bizType)
        {
            case BIZ_GRADE:
            case BIZ_SCHEDULE:
                ownerId = bizId;
                break;
            case BIZ_CERTIFICATE:
                ownerId = sysPrintDataMapper.selectUserIdByCertId(bizId);
                break;
            case BIZ_EXAM_TICKET:
                ownerId = sysPrintDataMapper.selectUserIdBySeatId(bizId);
                break;
            case BIZ_INVIGILATION:
                ownerId = sysPrintDataMapper.selectUserIdByInvigilationId(bizId);
                break;
            default:
                ownerId = null;
        }
        if (ownerId == null || !ownerId.equals(currentUserId))
        {
            throw new ServiceException("无权访问该凭证数据", 403);
        }
    }

    private String schoolName()
    {
        String name = sysConfigService.selectConfigByKey("sys.school.name");
        return StringUtils.isNotEmpty(name) ? name : DEFAULT_SCHOOL;
    }

    private String doRender(SysPrintTemplate template, Map<String, Object> model)
    {
        Map<String, Object> ctx = PrintRenderUtils.escapeModel(model);
        ctx.putIfAbsent("serialNo", "");
        ctx.putIfAbsent("verifyCode", "");
        ctx.putIfAbsent("verifyTip", "预览版 · 未发放");
        return PrintRenderUtils.renderHtml(template.getContent(), ctx);
    }
}
