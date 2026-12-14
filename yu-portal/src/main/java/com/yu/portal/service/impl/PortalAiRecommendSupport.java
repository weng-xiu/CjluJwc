package com.yu.portal.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.yu.common.utils.text.StringUtils;
import com.yu.portal.mapper.PortalAiMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.service.impl.TpmCourseOfferingServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * 门户 AI 选课推荐：硬约束复用 + 多信号加权（A-9：从 {@link PortalAiServiceImpl} 拆出）。
 *
 * <p>硬约束直接调用既有选课校验（时间冲突/学分超限/容量已满/规则限制），保证推荐结果一定可选；
 * 打分信号全部来自培养方案、学分模块、修读进度、课程评教与容量余量，
 * 缺数据的信号不计入分母，每个推荐项都给出可核对的中文理由。</p>
 *
 * @author yu
 */
final class PortalAiRecommendSupport
{
    /** 推荐返回条数参数 */
    private static final String CFG_TOP_N = "ai.recommend.topN";

    /** 推荐学分上限参数（与 tpm.selection.maxCredits 同口径） */
    private static final String CFG_MAX_CREDITS = "ai.recommend.maxCredits";

    /** 打分信号权重 */
    private static final double W_PLAN = 0.30;
    private static final double W_MODULE_GAP = 0.25;
    private static final double W_PROGRESS = 0.15;
    private static final double W_QUALITY = 0.15;
    private static final double W_CAPACITY = 0.15;

    /** 参与打分的候选上限（防止极端数据量下逐条冲突校验耗时） */
    private static final int MAX_CANDIDATES = 40;

    private PortalAiRecommendSupport()
    {
    }

    static Map<String, Object> recommend(PortalAiMapper portalAiMapper, TpmSelectionRoundServiceImpl roundService,
            TpmCourseOfferingServiceImpl offeringService, TpmSelectionEnrollmentServiceImpl enrollmentService,
            SysConfigServiceImpl configService, Long studentId)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", studentId);
        Map<String, Object> profile = studentId == null ? null : portalAiMapper.selectStudentProfile(studentId);
        if (profile == null)
        {
            result.put("available", false);
            result.put("note", "未找到本人学籍信息，无法进行个性化推荐。");
            return result;
        }
        result.put("student", profile);

        TpmSelectionRound round = PortalAiSupport.findOngoingRound(roundService);
        if (round == null)
        {
            result.put("available", false);
            result.put("note", "当前没有进行中的选课轮次，推荐功能仅在选课时段内可用。");
            return result;
        }
        result.put("round", PortalAiSupport.describeRound(round));

        Map<String, Object> plan = portalAiMapper.selectPublishedPlan(PortalAiValueUtils.num(profile, "majorId") == null
                ? null : PortalAiValueUtils.num(profile, "majorId").longValue());

        // 已选清单（在册 result_status='1'，落选/候补与退课均不计入），门数与学分同时用于余量计算
        List<TpmSelectionEnrollment> selected = PortalAiSupport.listSelected(enrollmentService, studentId,
                round.getRoundId());
        Set<Long> selectedOfferingIds = new LinkedHashSet<>();
        double selectedCredit = 0d;
        for (TpmSelectionEnrollment e : selected)
        {
            if (e.getCourseOfferingId() != null)
            {
                selectedOfferingIds.add(e.getCourseOfferingId());
            }
        }

        TpmCourseOffering query = new TpmCourseOffering();
        query.setSemesterId(round.getSemesterId());
        query.setOfferingStatus("1");
        List<TpmCourseOffering> offerings = offeringService.selectTpmCourseOfferingListForPortal(query);
        if (offerings == null)
        {
            offerings = new ArrayList<>();
        }
        // 候选 = 本轮已确认开课 - 本人已选
        List<TpmCourseOffering> candidates = new ArrayList<>();
        List<Map<String, Object>> selectedViews = new ArrayList<>();
        Set<Long> selectedCourseIds = new LinkedHashSet<>();
        for (TpmCourseOffering o : offerings)
        {
            if (selectedOfferingIds.contains(o.getOfferingId()))
            {
                selectedCredit += PortalAiValueUtils.dbl(o.getCredit());
                Map<String, Object> sv = new LinkedHashMap<>();
                sv.put("offeringId", o.getOfferingId());
                sv.put("courseId", o.getCourseId());
                sv.put("courseName", o.getCourseName());
                sv.put("credit", o.getCredit());
                sv.put("teacherName", o.getTeacherName());
                selectedViews.add(sv);
                if (o.getCourseId() != null)
                {
                    selectedCourseIds.add(o.getCourseId());
                }
                continue;
            }
            if (o.getCourseId() != null && selectedCourseIds.contains(o.getCourseId()))
            {
                // 同一课程已有其它教学班在选，不再重复推荐同课程班次
                continue;
            }
            candidates.add(o);
        }
        result.put("selected", selectedViews);

        int maxCourses = round.getMaxCoursesPerStudent() == null ? 0 : round.getMaxCoursesPerStudent();
        int remainingCourses = maxCourses > 0 ? maxCourses - selectedViews.size() : Integer.MAX_VALUE;
        double maxCredits = PortalAiValueUtils.doubleConfig(configService, CFG_MAX_CREDITS, 30d);
        double remainingCredit = maxCredits - selectedCredit;
        Map<String, Object> quota = new LinkedHashMap<>();
        quota.put("maxCourses", round.getMaxCoursesPerStudent());
        quota.put("maxCredits", maxCredits);
        quota.put("selectedCourses", selectedViews.size());
        quota.put("selectedCredit", PortalAiValueUtils.round2(selectedCredit));
        quota.put("remainingCourses", remainingCourses == Integer.MAX_VALUE ? null : remainingCourses);
        quota.put("remainingCredit", PortalAiValueUtils.round2(remainingCredit));
        result.put("quota", quota);

        if (candidates.isEmpty())
        {
            result.put("available", true);
            result.put("items", new ArrayList<>());
            result.put("note", "本轮已确认开课的课程均已在本人选课清单中，暂无新的推荐候选。");
            return result;
        }
        if (remainingCourses <= 0 || remainingCredit <= 0)
        {
            result.put("available", true);
            result.put("items", new ArrayList<>());
            result.put("note", "本人本轮已选门数或学分已达上限，请先退课或联系教务处调整后再选。");
            return result;
        }

        // 批量取信号数据，避免逐条查询
        List<Long> courseIds = new ArrayList<>();
        for (TpmCourseOffering o : candidates)
        {
            if (o.getCourseId() != null)
            {
                courseIds.add(o.getCourseId());
            }
        }
        Map<Long, Map<String, Object>> courseInfo = courseIds.isEmpty()
                ? new LinkedHashMap<>()
                : PortalAiValueUtils.mapById(portalAiMapper.selectCourseInfoByIds(courseIds), "courseId");
        Map<String, Map<String, Object>> moduleRequire = new LinkedHashMap<>();
        Long planId = plan == null ? null : PortalAiValueUtils.longOf(PortalAiValueUtils.num(plan, "planId"));
        if (planId != null)
        {
            for (Map<String, Object> m : portalAiMapper.selectPlanModuleRequire(planId))
            {
                moduleRequire.put(PortalAiValueUtils.str(m, "creditType"), m);
            }
        }
        Map<String, Double> earnedByCategory = new LinkedHashMap<>();
        for (Map<String, Object> e : portalAiMapper.selectStudentEarnedByCategory(studentId))
        {
            earnedByCategory.put(PortalAiValueUtils.str(e, "creditType"),
                    PortalAiValueUtils.dbl(PortalAiValueUtils.num(e, "earnedCredit")));
        }
        Map<Long, Map<String, Object>> evalStat = courseIds.isEmpty()
                ? new LinkedHashMap<>()
                : PortalAiValueUtils.mapById(portalAiMapper.selectCourseEvalStat(courseIds), "courseId");
        Map<String, Object> evalGlobal = portalAiMapper.selectEvalGlobalAvg();
        Double globalEvalAvg = evalGlobal == null ? null : PortalAiValueUtils.num(evalGlobal, "globalAvgScore");
        Double studied = null;
        Map<String, Object> progress = portalAiMapper.selectStudentSemesterProgress(studentId);
        if (progress != null)
        {
            studied = PortalAiValueUtils.num(progress, "studiedSemesters");
        }
        int nextSemesterOrder = studied == null ? 1 : studied.intValue() + 1;

        List<Map<String, Object>> items = new ArrayList<>();
        List<Map<String, Object>> excluded = new ArrayList<>();
        int checked = 0;
        for (TpmCourseOffering o : candidates)
        {
            if (checked >= MAX_CANDIDATES)
            {
                break;
            }
            checked++;
            List<ConflictWarning> conflicts = enrollmentService.checkSelectionConflicts(studentId,
                    o.getOfferingId(), round.getRoundId());
            if (conflicts != null && !conflicts.isEmpty())
            {
                Map<String, Object> ex = new LinkedHashMap<>();
                ex.put("offeringId", o.getOfferingId());
                ex.put("courseName", o.getCourseName());
                ex.put("teacherName", o.getTeacherName());
                List<String> reasons = new ArrayList<>();
                for (ConflictWarning w : conflicts)
                {
                    reasons.add(w.getMessage());
                }
                ex.put("reasons", reasons);
                excluded.add(ex);
                continue;
            }
            items.add(scoreCandidate(o, courseInfo, planId, moduleRequire, earnedByCategory,
                    evalStat, globalEvalAvg, nextSemesterOrder));
        }
        items.sort((a, b) -> Double.compare(PortalAiValueUtils.dbl(PortalAiValueUtils.num(b, "score")),
                PortalAiValueUtils.dbl(PortalAiValueUtils.num(a, "score"))));
        int topN = PortalAiValueUtils.intConfig(configService, CFG_TOP_N, 8);
        if (items.size() > topN)
        {
            items = new ArrayList<>(items.subList(0, topN));
        }
        int rank = 1;
        for (Map<String, Object> item : items)
        {
            item.put("rank", rank++);
        }
        result.put("available", true);
        result.put("items", items);
        result.put("excluded", excluded);
        result.put("signalNote", buildSignalNote(plan, globalEvalAvg, studied));
        if (items.isEmpty())
        {
            result.put("note", "本轮剩余候选课程均与本人已选课程存在冲突或不再适用，详见「未推荐原因」。");
        }
        return result;
    }

    /**
     * 单个候选课程打分，返回可直接渲染的视图（含分数、信号明细与中文理由）
     */
    private static Map<String, Object> scoreCandidate(TpmCourseOffering o,
            Map<Long, Map<String, Object>> courseInfo, Long planId, Map<String, Map<String, Object>> moduleRequire,
            Map<String, Double> earnedByCategory, Map<Long, Map<String, Object>> evalStat, Double globalEvalAvg,
            int nextSemesterOrder)
    {
        Map<String, Object> info = o.getCourseId() == null ? null : courseInfo.get(o.getCourseId());
        List<Map<String, Object>> signals = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        double weighted = 0d;
        double weightSum = 0d;

        // 1) 培养方案一致性：课程是否属于本人所属方案
        if (planId != null && info != null)
        {
            Long coursePlanId = PortalAiValueUtils.longOf(PortalAiValueUtils.num(info, "planId"));
            boolean inPlan = coursePlanId != null && coursePlanId.equals(planId);
            double v = inPlan ? 1d : 0d;
            signals.add(PortalAiValueUtils.signal("PLAN", "培养方案匹配", v, W_PLAN,
                    inPlan ? "属于本人培养方案内的课程" : "不在本人培养方案内"));
            weighted += v * W_PLAN;
            weightSum += W_PLAN;
            if (inPlan)
            {
                reasons.add("本人专业培养方案内课程");
            }
        }

        // 2) 学分模块缺口：该课程所属模块距离方案要求还差多少学分
        String category = info == null ? null : PortalAiValueUtils.str(info, "courseCategory");
        if (StringUtils.isNotEmpty(category) && moduleRequire.containsKey(category))
        {
            double required = PortalAiValueUtils.dbl(PortalAiValueUtils.num(moduleRequire.get(category), "requiredCredit"));
            double earned = earnedByCategory.getOrDefault(category, 0d);
            if (required > 0)
            {
                double gapRatio = PortalAiValueUtils.clamp((required - earned) / required);
                String typeName = PortalAiValueUtils.str(moduleRequire.get(category), "creditTypeName");
                signals.add(PortalAiValueUtils.signal("MODULE", "模块学分缺口", gapRatio, W_MODULE_GAP,
                        (StringUtils.isEmpty(typeName) ? category : typeName) + "模块要求 "
                                + PortalAiValueUtils.trim(required)
                                + " 学分，已获得 " + PortalAiValueUtils.trim(earned) + " 学分"));
                weighted += gapRatio * W_MODULE_GAP;
                weightSum += W_MODULE_GAP;
                if (gapRatio > 0)
                {
                    reasons.add("可补「" + (StringUtils.isEmpty(typeName) ? category : typeName) + "」模块学分 "
                            + PortalAiValueUtils.trim(required - earned) + " 分");
                }
            }
        }

        // 3) 修读进度：建议学期与本人当前进度的贴近程度
        Double semesterOrder = info == null ? null : PortalAiValueUtils.num(info, "semesterOrder");
        if (semesterOrder != null && semesterOrder > 0)
        {
            double diff = Math.abs(semesterOrder - nextSemesterOrder);
            double v = PortalAiValueUtils.clamp(1d - diff / 3d);
            signals.add(PortalAiValueUtils.signal("PROGRESS", "修读进度契合", v, W_PROGRESS,
                    "方案建议第 " + PortalAiValueUtils.trim(semesterOrder) + " 学期修读，本人当前为第 "
                            + nextSemesterOrder + " 学期"));
            weighted += v * W_PROGRESS;
            weightSum += W_PROGRESS;
            if (v >= 0.99d)
            {
                reasons.add("与当前修读进度一致");
            }
        }

        // 4) 课程质量：以该课程历史评教均分相对全校均分的差值折算
        Map<String, Object> ev = o.getCourseId() == null ? null : evalStat.get(o.getCourseId());
        Double courseEvalAvg = ev == null ? null : PortalAiValueUtils.num(ev, "avgScore");
        if (courseEvalAvg != null && globalEvalAvg != null && globalEvalAvg > 0)
        {
            double v = PortalAiValueUtils.clamp(0.5d + (courseEvalAvg - globalEvalAvg) / 20d);
            signals.add(PortalAiValueUtils.signal("QUALITY", "课程评教水平", v, W_QUALITY,
                    "评教均分 " + PortalAiValueUtils.trim(courseEvalAvg) + "，全校均分 "
                            + PortalAiValueUtils.trim(globalEvalAvg)
                            + "（" + PortalAiValueUtils.trim(PortalAiValueUtils.dbl(
                                    PortalAiValueUtils.num(ev, "evalCount"))) + " 份评价）"));
            weighted += v * W_QUALITY;
            weightSum += W_QUALITY;
            if (courseEvalAvg > globalEvalAvg)
            {
                reasons.add("评教分高于全校均值");
            }
        }

        // 5) 容量可得性：剩余容量占比，余量越大越容易选中
        Double maxStudents = o.getMaxStudents() == null ? null : o.getMaxStudents().doubleValue();
        if (maxStudents != null && maxStudents > 0)
        {
            int enrolled = o.getEnrolledCount() == null ? 0 : o.getEnrolledCount();
            double v = PortalAiValueUtils.clamp((maxStudents - enrolled) / maxStudents);
            signals.add(PortalAiValueUtils.signal("CAPACITY", "容量余量", v, W_CAPACITY,
                    "已选 " + enrolled + " 人，容量 " + PortalAiValueUtils.trim(maxStudents) + " 人"));
            weighted += v * W_CAPACITY;
            weightSum += W_CAPACITY;
            if (v < 0.15d)
            {
                reasons.add("剩余容量偏少，可能进入候补抽签");
            }
        }

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("offeringId", o.getOfferingId());
        item.put("courseId", o.getCourseId());
        item.put("courseName", o.getCourseName());
        item.put("courseCode", o.getCourseCode());
        item.put("teacherName", o.getTeacherName());
        item.put("credit", o.getCredit());
        item.put("maxStudents", o.getMaxStudents());
        item.put("enrolledCount", o.getEnrolledCount());
        item.put("courseCategory", category);
        item.put("semesterOrder", semesterOrder);
        item.put("score", weightSum == 0 ? null : PortalAiValueUtils.round1(weighted / weightSum * 100d));
        item.put("signals", signals);
        item.put("reasons", reasons.isEmpty() ? listDefaultReasons(o) : reasons);
        return item;
    }

    private static List<String> listDefaultReasons(TpmCourseOffering o)
    {
        List<String> reasons = new ArrayList<>();
        reasons.add("本轮已确认开课且与本人已选课程无冲突");
        if (o.getCredit() != null)
        {
            reasons.add("计 " + PortalAiValueUtils.trim(o.getCredit().doubleValue()) + " 学分");
        }
        return reasons;
    }

    private static String buildSignalNote(Map<String, Object> plan, Double globalEvalAvg, Double studiedSemesters)
    {
        List<String> notes = new ArrayList<>();
        notes.add(plan == null ? "未找到本人专业的已发布培养方案，「培养方案匹配」「模块学分缺口」两项信号不参与评分"
                : "培养方案：" + PortalAiValueUtils.str(plan, "planName") + "（要求 "
                        + PortalAiValueUtils.trim(PortalAiValueUtils.dbl(
                                PortalAiValueUtils.num(plan, "totalCredits"))) + " 学分）");
        notes.add(globalEvalAvg == null ? "暂无可用的课程评教数据，「课程评教水平」不参与评分"
                : "全校评教均分 " + PortalAiValueUtils.trim(globalEvalAvg));
        notes.add(studiedSemesters == null || studiedSemesters == 0
                ? "尚无成绩记录，修读进度按第 1 学期估算" : "已修读 " + studiedSemesters.intValue() + " 个学期");
        return String.join("；", notes) + "。";
    }
}
