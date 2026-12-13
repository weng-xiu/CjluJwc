package com.yu.system.service.impl;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysPrintTemplate;
import com.yu.system.mapper.SysPrintDataMapper;

/**
 * 电子凭证发放记录工厂（A-9：从 {@link SysPrintServiceImpl} 拆出）。
 *
 * @author yu
 */
final class PrintRecordFactory
{
    private PrintRecordFactory()
    {
    }

    static SysPrintRecord newRecord(String bizType, Long bizId, Long semesterId, SysPrintTemplate template,
            Map<String, Object> model, String channel, SysPrintDataMapper mapper)
    {
        SysPrintRecord record = new SysPrintRecord();
        record.setBizType(bizType);
        record.setBizId(bizId);
        record.setTitle(PrintModelAssembler.str(model.get("title")));
        record.setSerialNo(generateSerialNo(bizType));
        record.setVerifyCode(generateVerifyCode());
        record.setTemplateCode(template.getTemplateCode());
        Object person = model.get("personName");
        record.setReceiveName(person == null ? null : String.valueOf(person));
        record.setReceiveId(resolveReceiveId(bizType, bizId, mapper));
        record.setIssueChannel(channel);
        record.setIssueBy(SecurityUtils.getUsername());
        record.setIssueTime(new Date());
        record.setStatus("0");
        record.setCreateBy(SecurityUtils.getUsername());
        record.setCreateTime(new Date());
        return record;
    }

    private static Long resolveReceiveId(String bizType, Long bizId, SysPrintDataMapper mapper)
    {
        switch (bizType)
        {
            case PrintBizTypes.GRADE:
            case PrintBizTypes.SCHEDULE:
                return bizId;
            case PrintBizTypes.CERTIFICATE:
                return mapper.selectUserIdByCertId(bizId);
            case PrintBizTypes.EXAM_TICKET:
                return mapper.selectUserIdBySeatId(bizId);
            case PrintBizTypes.INVIGILATION:
                return mapper.selectUserIdByInvigilationId(bizId);
            default:
                return null;
        }
    }

    private static String generateSerialNo(String bizType)
    {
        String prefix = bizType.substring(0, 1);
        return "P" + prefix + new SimpleDateFormat("yyyyMMddHHmmss").format(new Date())
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    private static String generateVerifyCode()
    {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }
}
