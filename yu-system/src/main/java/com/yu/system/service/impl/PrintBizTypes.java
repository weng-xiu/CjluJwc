package com.yu.system.service.impl;

import java.util.HashMap;
import java.util.Map;

/**
 * 打印凭证业务类型常量与中文名（A-9：从 {@link SysPrintServiceImpl} 拆出的类型字典）。
 *
 * @author yu
 */
final class PrintBizTypes
{
    static final String GRADE = "GRADE";
    static final String SCHEDULE = "SCHEDULE";
    static final String CERTIFICATE = "CERTIFICATE";
    static final String EXAM_TICKET = "EXAM_TICKET";
    static final String INVIGILATION = "INVIGILATION";

    private static final Map<String, String> LABELS = new HashMap<>();
    static
    {
        LABELS.put(GRADE, "成绩证明单");
        LABELS.put(SCHEDULE, "课表");
        LABELS.put(CERTIFICATE, "证书");
        LABELS.put(EXAM_TICKET, "准考证");
        LABELS.put(INVIGILATION, "监考通知单");
    }

    private PrintBizTypes()
    {
    }

    static boolean supports(String bizType)
    {
        return LABELS.containsKey(bizType);
    }

    static String labelOf(String bizType)
    {
        return LABELS.getOrDefault(bizType, bizType);
    }
}
