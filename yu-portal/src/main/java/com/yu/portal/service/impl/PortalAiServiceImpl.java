package com.yu.portal.service.impl;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.yu.portal.mapper.PortalAiMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.tpm.service.impl.TpmCourseOfferingServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * 门户 AI 分析实现（Phase34 AI应用试点）
 *
 * 选课推荐采用「硬约束复用 + 多信号加权」口径：
 * 硬约束直接调用既有选课校验（时间冲突/学分超限/容量已满/规则限制），保证推荐结果一定可选，
 * 不会出现「推荐了却选不上」；打分信号全部来自培养方案、学分模块、修读进度、课程评教与容量余量，
 * 缺数据的信号不计入分母，每个推荐项都给出可核对的中文理由。
 *
 * @author yu
 * @date 2026-09-26
 */
@Service
public class PortalAiServiceImpl
{
    @Autowired
    private PortalAiMapper portalAiMapper;

    @Autowired
    private TpmSelectionRoundServiceImpl tpmSelectionRoundService;

    @Autowired
    private TpmCourseOfferingServiceImpl tpmCourseOfferingService;

    @Autowired
    private TpmSelectionEnrollmentServiceImpl tpmSelectionEnrollmentService;

    @Autowired
    private SysConfigServiceImpl configService;

    public Map<String, Object> recommendCourses(Long studentId)
    {
        return PortalAiRecommendSupport.recommend(portalAiMapper, tpmSelectionRoundService,
                tpmCourseOfferingService, tpmSelectionEnrollmentService, configService, studentId);
    }

    public Map<String, Object> buildPortrait(Long studentId)
    {
        return PortalAiProfileSupport.buildPortrait(portalAiMapper, tpmSelectionRoundService,
                tpmSelectionEnrollmentService, studentId);
    }
}
