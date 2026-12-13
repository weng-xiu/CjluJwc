package com.yu.portal.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.yu.common.utils.text.StringUtils;
import com.yu.portal.mapper.PortalAiMapper;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * 门户 AI 学业画像：六维评分与短板建议（A-9：从 {@link PortalAiServiceImpl} 拆出）。
 *
 * <p>各维度均由成绩、培养方案、选课与预警表实数计算，缺少数据的维度会标注原因，不由模型生成。</p>
 *
 * @author yu
 */
final class PortalAiProfileSupport
{
    private PortalAiProfileSupport()
    {
    }

    static Map<String, Object> buildPortrait(PortalAiMapper portalAiMapper, TpmSelectionRoundServiceImpl roundService,
            TpmSelectionEnrollmentServiceImpl enrollmentService, Long studentId)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", studentId);
        Map<String, Object> profile = studentId == null ? null : portalAiMapper.selectStudentProfile(studentId);
        if (profile == null)
        {
            result.put("available", false);
            result.put("note", "未找到本人学籍信息，无法生成学业画像。");
            return result;
        }
        result.put("student", profile);
        Map<String, Object> plan = portalAiMapper.selectPublishedPlan(
                PortalAiValueUtils.longOf(PortalAiValueUtils.num(profile, "majorId")));
        result.put("plan", plan);
        Map<String, Object> summary = portalAiMapper.selectStudentGradeSummary(studentId);
        result.put("gradeSummary", summary);
        Map<String, Object> peer = portalAiMapper.selectPeerGradeSummary(
                PortalAiValueUtils.longOf(PortalAiValueUtils.num(profile, "majorId")),
                PortalAiValueUtils.integerOf(PortalAiValueUtils.num(profile, "enrollmentYear")));
        result.put("peerSummary", peer);
        List<Map<String, Object>> grades = portalAiMapper.selectRecentGrades(studentId, 20);
        result.put("grades", grades);
        result.put("warnings", portalAiMapper.selectStudentWarnings(studentId));

        // 模块达成情况（要求学分 / 已获得学分 / 达成率）
        List<Map<String, Object>> modules = new ArrayList<>();
        Long planId = plan == null ? null : PortalAiValueUtils.longOf(PortalAiValueUtils.num(plan, "planId"));
        if (planId != null)
        {
            Map<String, Double> earned = new LinkedHashMap<>();
            for (Map<String, Object> e : portalAiMapper.selectStudentEarnedByCategory(studentId))
            {
                earned.put(PortalAiValueUtils.str(e, "creditType"),
                        PortalAiValueUtils.dbl(PortalAiValueUtils.num(e, "earnedCredit")));
            }
            for (Map<String, Object> r : portalAiMapper.selectPlanModuleRequire(planId))
            {
                double required = PortalAiValueUtils.dbl(PortalAiValueUtils.num(r, "requiredCredit"));
                double got = earned.getOrDefault(PortalAiValueUtils.str(r, "creditType"), 0d);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("creditType", PortalAiValueUtils.str(r, "creditType"));
                m.put("creditTypeName", PortalAiValueUtils.str(r, "creditTypeName"));
                m.put("requiredCredit", required);
                m.put("earnedCredit", PortalAiValueUtils.round2(got));
                m.put("rate", required > 0
                        ? PortalAiValueUtils.round1(Math.min(got / required, 1d) * 100) : null);
                m.put("courseCount", PortalAiValueUtils.num(r, "courseCount"));
                modules.add(m);
            }
        }
        result.put("modules", modules);
        result.put("categoryScores", portalAiMapper.selectCategoryScoreStat(studentId));

        List<Map<String, Object>> dims = buildDims(portalAiMapper, roundService, enrollmentService, profile, plan,
                summary, peer, modules, studentId);
        result.put("dims", dims);
        result.put("overallScore", overall(dims));
        result.put("suggestions", buildSuggestions(dims, modules, summary));
        result.put("available", true);
        result.put("note", "画像各维度均由成绩、培养方案、选课与预警表实数计算，缺少数据的维度会标注原因。");
        return result;
    }

    /**
     * 六维画像：成绩水平、学分达成、结构均衡、学习进度、学业风险、修读积极性
     */
    private static List<Map<String, Object>> buildDims(PortalAiMapper portalAiMapper,
            TpmSelectionRoundServiceImpl roundService, TpmSelectionEnrollmentServiceImpl enrollmentService,
            Map<String, Object> profile, Map<String, Object> plan, Map<String, Object> summary,
            Map<String, Object> peer, List<Map<String, Object>> modules, Long studentId)
    {
        List<Map<String, Object>> dims = new ArrayList<>();
        Double avgScore = summary == null ? null : PortalAiValueUtils.num(summary, "avgScore");
        Double peerAvg = peer == null ? null : PortalAiValueUtils.num(peer, "peerAvgScore");
        Integer peerCount = peer == null ? null : PortalAiValueUtils.integerOf(PortalAiValueUtils.num(peer, "peerCount"));
        if (avgScore == null)
        {
            dims.add(PortalAiValueUtils.dim("SCORE", "成绩水平", null, "尚无任何成绩记录，暂无法评价"));
        }
        else
        {
            StringBuilder text = new StringBuilder("加权平均成绩 ")
                    .append(PortalAiValueUtils.trim(avgScore)).append(" 分");
            if (peerAvg != null)
            {
                double diff = PortalAiValueUtils.round1(avgScore - peerAvg);
                text.append("，").append(diff >= 0 ? "高于" : "低于").append("同专业同年级均分 ")
                        .append(PortalAiValueUtils.trim(Math.abs(diff))).append(" 分（对比样本 ")
                        .append(peerCount == null ? 0 : peerCount).append(" 人）");
            }
            else
            {
                text.append("，暂无同专业同年级可对比样本");
            }
            dims.add(PortalAiValueUtils.dim("SCORE", "成绩水平", PortalAiValueUtils.round1(avgScore),
                    text.toString()));
        }

        double earnedCredit = summary == null ? 0d
                : PortalAiValueUtils.dbl(PortalAiValueUtils.num(summary, "earnedCredit"));
        double planCredit = plan == null ? 0d
                : PortalAiValueUtils.dbl(PortalAiValueUtils.num(plan, "totalCredits"));
        if (planCredit > 0)
        {
            dims.add(PortalAiValueUtils.dim("CREDIT", "学分达成",
                    PortalAiValueUtils.round1(Math.min(earnedCredit / planCredit, 1d) * 100),
                    "已获 " + PortalAiValueUtils.trim(earnedCredit) + " 学分 / 方案要求 "
                            + PortalAiValueUtils.trim(planCredit) + " 学分"));
        }
        else
        {
            dims.add(PortalAiValueUtils.dim("CREDIT", "学分达成", null, "未找到已发布培养方案的总学分要求，暂无法评价"));
        }

        // 结构均衡以「最短板模块达成率」衡量，任一模块滞后都会拉低该维度
        Double worst = null;
        String worstName = null;
        StringBuilder moduleText = new StringBuilder();
        for (Map<String, Object> m : modules)
        {
            double required = PortalAiValueUtils.dbl(PortalAiValueUtils.num(m, "requiredCredit"));
            if (required <= 0)
            {
                continue;
            }
            double rate = Math.min(PortalAiValueUtils.dbl(PortalAiValueUtils.num(m, "earnedCredit")) / required, 1d);
            if (worst == null || rate < worst)
            {
                worst = rate;
                worstName = StringUtils.isEmpty(PortalAiValueUtils.str(m, "creditTypeName"))
                        ? PortalAiValueUtils.str(m, "creditType") : PortalAiValueUtils.str(m, "creditTypeName");
            }
            if (moduleText.length() > 0)
            {
                moduleText.append("、");
            }
            moduleText.append(StringUtils.isEmpty(PortalAiValueUtils.str(m, "creditTypeName"))
                    ? PortalAiValueUtils.str(m, "creditType") : PortalAiValueUtils.str(m, "creditTypeName"))
                    .append(" ").append(PortalAiValueUtils.trim(rate * 100)).append("%");
        }
        if (worst == null)
        {
            dims.add(PortalAiValueUtils.dim("BALANCE", "结构均衡", null,
                    "培养方案未配置学分模块要求，暂无法评价结构均衡度"));
        }
        else
        {
            dims.add(PortalAiValueUtils.dim("BALANCE", "结构均衡", PortalAiValueUtils.round1(worst * 100),
                    "最短板为「" + worstName + "」，各模块达成率：" + moduleText));
        }

        // 学习进度：实际完成比例与按学期数推算的理论进度对比
        Map<String, Object> progress = portalAiMapper.selectStudentSemesterProgress(studentId);
        Double studied = progress == null ? null : PortalAiValueUtils.num(progress, "studiedSemesters");
        if (planCredit > 0 && studied != null && studied > 0)
        {
            double expected = Math.min(studied / 8d, 1d);
            double actual = Math.min(earnedCredit / planCredit, 1d);
            double value = expected <= 0 ? 100d
                    : PortalAiValueUtils.round1(Math.min(actual / expected, 1.2d) / 1.2d * 100d);
            dims.add(PortalAiValueUtils.dim("PROGRESS", "学习进度", value,
                    "已修 " + studied.intValue() + " 个学期，完成 " + PortalAiValueUtils.trim(actual * 100)
                            + "% 学分，理论进度 " + PortalAiValueUtils.trim(expected * 100) + "%"));
        }
        else
        {
            dims.add(PortalAiValueUtils.dim("PROGRESS", "学习进度", null, "缺少成绩或方案数据，暂无法计算学习进度"));
        }

        Map<String, Object> warn = portalAiMapper.selectStudentWarningSummary(studentId);
        int warnTotal = warn == null ? 0 : (int) PortalAiValueUtils.dbl(PortalAiValueUtils.num(warn, "total"));
        int unresolved = warn == null ? 0
                : (int) PortalAiValueUtils.dbl(PortalAiValueUtils.num(warn, "unresolved"));
        Double maxLevel = warn == null ? null : PortalAiValueUtils.num(warn, "maxLevel");
        double risk = 100d - unresolved * 20d;
        if (maxLevel != null && maxLevel >= 2)
        {
            risk -= 20d;
        }
        risk = Math.max(risk, 0d);
        dims.add(PortalAiValueUtils.dim("RISK", "学业风险", PortalAiValueUtils.round1(risk), warnTotal == 0
                ? "无任何学业预警记录" : "累计预警 " + warnTotal + " 条，其中未解决 " + unresolved + " 条"
                        + (maxLevel == null ? "" : "，最高等级 " + maxLevel.intValue())));

        TpmSelectionRound round = PortalAiSupport.findOngoingRound(roundService);
        Long statRoundId = round == null ? null : round.getRoundId();
        int selectedCourses = 0;
        int droppedCourses = 0;
        TpmSelectionEnrollment eq = new TpmSelectionEnrollment();
        eq.setStudentId(studentId);
        if (statRoundId != null)
        {
            eq.setRoundId(statRoundId);
        }
        List<TpmSelectionEnrollment> enrollments = enrollmentService.selectTpmSelectionEnrollmentList(eq);
        if (enrollments != null)
        {
            for (TpmSelectionEnrollment e : enrollments)
            {
                if ("3".equals(e.getResultStatus()))
                {
                    droppedCourses++;
                }
                else if ("1".equals(e.getResultStatus()))
                {
                    selectedCourses++;
                }
            }
        }
        Integer maxCourses = round == null || round.getMaxCoursesPerStudent() == null ? 0
                : round.getMaxCoursesPerStudent();
        if (maxCourses > 0)
        {
            dims.add(PortalAiValueUtils.dim("ENGAGE", "修读积极性",
                    PortalAiValueUtils.round1(Math.min(selectedCourses * 1.0 / maxCourses, 1d) * 100),
                    "本轮选中 " + selectedCourses + " 门（上限 " + maxCourses + " 门），退课 " + droppedCourses + " 次"));
        }
        else
        {
            dims.add(PortalAiValueUtils.dim("ENGAGE", "修读积极性", null,
                    selectedCourses > 0 ? "当前无进行中轮次，已选 " + selectedCourses + " 门不作进度评价"
                            : "尚无选课记录，暂无法评价修读积极性"));
        }
        return dims;
    }

    private static Double overall(List<Map<String, Object>> dims)
    {
        double sum = 0d;
        int n = 0;
        for (Map<String, Object> d : dims)
        {
            Object v = d.get("value");
            if (v instanceof Number)
            {
                sum += ((Number) v).doubleValue();
                n++;
            }
        }
        return n == 0 ? null : PortalAiValueUtils.round1(sum / n);
    }

    /**
     * 建议按维度短板生成，全部为可核对的规则结论（不由模型生成）
     */
    private static List<String> buildSuggestions(List<Map<String, Object>> dims, List<Map<String, Object>> modules,
            Map<String, Object> summary)
    {
        List<String> tips = new ArrayList<>();
        for (Map<String, Object> d : dims)
        {
            Object v = d.get("value");
            if (!(v instanceof Number))
            {
                continue;
            }
            double value = ((Number) v).doubleValue();
            String code = PortalAiValueUtils.str(d, "code");
            if (value >= 80)
            {
                continue;
            }
            if ("SCORE".equals(code))
            {
                tips.add(value < 60 ? "平均成绩低于 60 分，建议优先复核不及格课程并申请重修或补考安排。"
                        : "平均成绩 " + PortalAiValueUtils.trim(value) + " 分，仍有提升空间，建议关注平时成绩占比高的课程。");
            }
            else if ("CREDIT".equals(code))
            {
                tips.add("总学分达成率 " + PortalAiValueUtils.trim(value) + "%，请按培养方案剩余学分倒排各学期选课门数。");
            }
            else if ("BALANCE".equals(code))
            {
                String lag = null;
                double lagRate = 2;
                for (Map<String, Object> m : modules)
                {
                    double required = PortalAiValueUtils.dbl(PortalAiValueUtils.num(m, "requiredCredit"));
                    if (required <= 0)
                    {
                        continue;
                    }
                    double rate = PortalAiValueUtils.dbl(PortalAiValueUtils.num(m, "earnedCredit")) / required;
                    if (rate < lagRate)
                    {
                        lagRate = rate;
                        lag = StringUtils.isEmpty(PortalAiValueUtils.str(m, "creditTypeName"))
                                ? PortalAiValueUtils.str(m, "creditType")
                                : PortalAiValueUtils.str(m, "creditTypeName");
                    }
                }
                tips.add("「" + lag + "」模块学分完成度最低，建议优先补足该模块课程，避免毕业审核时出现结构缺漏。");
            }
            else if ("PROGRESS".equals(code))
            {
                tips.add("学分完成进度落后于按学期推算的理论进度，建议与教学秘书核对后续学期的开课安排。");
            }
            else if ("RISK".equals(code))
            {
                tips.add("存在未处理的学业预警，请及时联系辅导员或教学秘书确认帮扶措施并跟进解除条件。");
            }
            else if ("ENGAGE".equals(code))
            {
                tips.add("本轮选课门数未达上限，可在剩余容量内补选契合培养方案缺口的课程。");
            }
        }
        if (tips.isEmpty())
        {
            Double fail = summary == null ? null : PortalAiValueUtils.num(summary, "failCount");
            tips.add(fail != null && fail > 0
                    ? "各维度表现均达到 80 分以上，但仍有 " + fail.intValue() + " 门不及格课程，请留意重修安排。"
                    : "各维度表现均达到 80 分以上，保持当前修读节奏即可。");
        }
        return tips;
    }
}
