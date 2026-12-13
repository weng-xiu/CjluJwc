package com.yu.sam.service.impl;

import java.util.Date;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.sam.mapper.SamGraduationReviewMapper;
import com.yu.sam.mapper.SamWarningDataMapper;
import com.yu.sam.domain.SamGraduationReview;
import com.yu.sam.service.ISamGraduationReviewService;

@Service
public class SamGraduationReviewServiceImpl implements ISamGraduationReviewService
{
    private static final Logger log = LoggerFactory.getLogger(SamGraduationReviewServiceImpl.class);

    /** F2 按版比对：解析快照定格 JSON（静态实例，无需 Spring Bean） */
    private static final ObjectMapper SNAPSHOT_MAPPER = new ObjectMapper();

    @Autowired
    private SamGraduationReviewMapper samGraduationReviewMapper;

    @Autowired
    private SamWarningDataMapper samWarningDataMapper;

    /** 是否启用"培养方案学分结构分项比对"口径（数据治理完成后开启；默认关闭以保留旧口径，规避历史结论突变风险）。 */
    @Value("${sam.review.usePlanCredit:false}")
    private boolean usePlanCredit;

    @Override
    public SamGraduationReview selectSamGraduationReviewByReviewId(Long reviewId) { return samGraduationReviewMapper.selectSamGraduationReviewByReviewId(reviewId); }
    @Override
    public List<SamGraduationReview> selectSamGraduationReviewList(SamGraduationReview samGraduationReview) { return samGraduationReviewMapper.selectSamGraduationReviewList(samGraduationReview); }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertSamGraduationReview(SamGraduationReview samGraduationReview) { samGraduationReview.setCreateTime(DateUtils.getNowDate()); return samGraduationReviewMapper.insertSamGraduationReview(samGraduationReview); }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateSamGraduationReview(SamGraduationReview samGraduationReview) { samGraduationReview.setUpdateTime(DateUtils.getNowDate()); return samGraduationReviewMapper.updateSamGraduationReview(samGraduationReview); }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSamGraduationReviewByReviewId(Long reviewId) { return samGraduationReviewMapper.deleteSamGraduationReviewByReviewId(reviewId); }
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteSamGraduationReviewByReviewIds(Long[] reviewIds) { return samGraduationReviewMapper.deleteSamGraduationReviewByReviewIds(reviewIds); }

    /**
     * 自动审核毕业资格
     * 校验条件：学分达标、无不及格课程、英语合格、体育合格
     * 数据来源：跨模块查询 aem_grade_record + tpm_course_library + tpm_training_plan/tpm_credit_structure
     *
     * <p>S2 判定修正：
     * <ul>
     *   <li>应修学分优先取学生所属培养方案规定学分（total_credits / 学分结构汇总），旧口径（已修学分之和）作为降级；</li>
     *   <li>英语/体育采用课程属性标记（course_category=FOREIGN_LANGUAGE/PE）判定，属性未完成治理时降级为课程名关键字，两者均无该门课程时视为无该项要求（合格）。</li>
     * </ul>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SamGraduationReview autoReview(Long studentId)
    {
        // 跨学期累计：统计全部学期的学分和不及格课程
        Double earnedCredits = samWarningDataMapper.selectStudentEarnedCredits(studentId, null);
        Integer failCount = samWarningDataMapper.selectStudentFailCourseCount(studentId, null);

        // === S2-1：应修学分口径（培养方案优先，降级为旧口径） ===
        Long planId = samWarningDataMapper.selectPlanIdByStudent(studentId);
        Double requiredCredits;
        String creditSource;
        if (usePlanCredit && planId != null) {
            Double planReq = samWarningDataMapper.selectPlanRequiredCredits(planId);
            if (planReq != null && planReq > 0) {
                requiredCredits = planReq;
                creditSource = "培养方案(planId=" + planId + ")";
            } else {
                requiredCredits = samWarningDataMapper.selectStudentRequiredCredits(studentId, null);
                creditSource = "降级-已修学分之和(方案未配置应修学分)";
            }
        } else {
            requiredCredits = samWarningDataMapper.selectStudentRequiredCredits(studentId, null);
            creditSource = usePlanCredit ? "降级-已修学分之和(无匹配方案)" : "旧口径-已修学分之和";
        }

        // === S2-2：英语/体育采用课程属性标记判定，属性缺失时降级关键字 ===
        Integer englishFail = countFailByAttributeOrKeyword(studentId, "FOREIGN_LANGUAGE", "英语");
        Integer peFail = countFailByAttributeOrKeyword(studentId, "PE", "体育");

        double earned = earnedCredits != null ? earnedCredits : 0.0;
        double required = requiredCredits != null ? requiredCredits : 0.0;

        SamGraduationReview review = new SamGraduationReview();
        review.setStudentId(studentId);
        review.setTotalCreditsEarned(earned);
        review.setRequiredCredits(required);

        // 学分校验
        boolean creditQualified = earned >= required;
        review.setIsCreditQualified(creditQualified ? "1" : "0");

        // 课程校验（无不及格课程）
        boolean courseQualified = failCount == null || failCount == 0;
        review.setIsCourseQualified(courseQualified ? "1" : "0");

        // 英语校验（所有英语类课程均通过）
        boolean englishQualified = englishFail == null || englishFail == 0;
        review.setIsEnglishQualified(englishQualified ? "1" : "0");

        // 体育校验（所有体育类课程均通过）
        boolean peQualified = peFail == null || peFail == 0;
        review.setIsPeQualified(peQualified ? "1" : "0");

        // 综合审核结果
        boolean allQualified = creditQualified && courseQualified && englishQualified && peQualified;
        review.setReviewStatus(allQualified ? "1" : "2");
        review.setReviewDate(new Date());
        review.setReviewer("系统自动审核");

        StringBuilder opinion = new StringBuilder();
        opinion.append("[").append(creditSource).append("] ");
        if (allQualified) {
            opinion.append("自动审核通过：学分达标").append(earned).append("/").append(required)
                   .append("，无不及格课程，英语/体育合格");
        } else {
            opinion.append("自动审核不通过：");
            if (!creditQualified) opinion.append("学分不达标(").append(earned).append("/").append(required).append(")；");
            if (!courseQualified) opinion.append("有").append(failCount).append("门不及格课程；");
            if (!englishQualified) opinion.append("英语课程未通过；");
            if (!peQualified) opinion.append("体育课程未通过；");
        }
        // 启用培养方案口径时附分项达成情况（为学生预审/差距清单提供依据）
        if (usePlanCredit && planId != null) {
            String breakdown = buildCreditSectionBreakdown(studentId, planId);
            if (breakdown != null && !breakdown.isEmpty()) {
                opinion.append(" 分项：").append(breakdown);
            }
        }
        review.setReviewOpinion(opinion.toString());
        review.setStatus("0");
        review.setCreateTime(DateUtils.getNowDate());

        samGraduationReviewMapper.insertSamGraduationReview(review);
        log.info("学生[{}]毕业资格自动审核完成：{}", studentId, allQualified ? "通过" : "不通过");
        return review;
    }

    /**
     * F2 按版自动审核：应修学分口径取自方案版本快照（发布时刻定格），
     * 已修学分/不及格/英语/体育仍取实时成绩——即“政策变更后按旧版方案追溯核验”。
     *
     * @param studentId  学生ID
     * @param snapshotId 方案版本快照ID
     * @return 审核结果（已落库）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SamGraduationReview autoReviewBySnapshot(Long studentId, Long snapshotId)
    {
        Map<String, Object> snap = samWarningDataMapper.selectPlanSnapshotForReview(snapshotId);
        if (snap == null)
        {
            throw new ServiceException("方案版本快照不存在(snapshotId=" + snapshotId + ")，无法按版审核");
        }

        Double earnedCredits = samWarningDataMapper.selectStudentEarnedCredits(studentId, null);
        Integer failCount = samWarningDataMapper.selectStudentFailCourseCount(studentId, null);

        // 定格应修口径：优先快照总学分，为空则汇总快照分项要求学分
        String version = snap.get("version") != null ? snap.get("version").toString() : null;
        List<Map<String, Object>> sections = parseSnapshotSections(snap.get("creditStructureJson"));
        Double snapTotal = snap.get("totalCredit") != null ? Double.parseDouble(snap.get("totalCredit").toString()) : null;
        Double requiredCredits;
        if (snapTotal != null && snapTotal > 0)
        {
            requiredCredits = snapTotal;
        }
        else
        {
            double sum = 0.0;
            for (Map<String, Object> s : sections)
            {
                sum += s.get("requiredCredit") != null ? Double.parseDouble(s.get("requiredCredit").toString()) : 0.0;
            }
            requiredCredits = sum > 0 ? sum : null;
        }
        String creditSource = "版本快照(snapshotId=" + snapshotId + (version != null ? ", version=" + version : "") + ")";

        Integer englishFail = countFailByAttributeOrKeyword(studentId, "FOREIGN_LANGUAGE", "英语");
        Integer peFail = countFailByAttributeOrKeyword(studentId, "PE", "体育");

        double earned = earnedCredits != null ? earnedCredits : 0.0;
        double required = requiredCredits != null ? requiredCredits : 0.0;

        SamGraduationReview review = new SamGraduationReview();
        review.setStudentId(studentId);
        review.setTotalCreditsEarned(earned);
        review.setRequiredCredits(required);

        boolean creditQualified = requiredCredits != null && earned >= required;
        review.setIsCreditQualified(creditQualified ? "1" : "0");
        boolean courseQualified = failCount == null || failCount == 0;
        review.setIsCourseQualified(courseQualified ? "1" : "0");
        boolean englishQualified = englishFail == null || englishFail == 0;
        review.setIsEnglishQualified(englishQualified ? "1" : "0");
        boolean peQualified = peFail == null || peFail == 0;
        review.setIsPeQualified(peQualified ? "1" : "0");

        boolean allQualified = creditQualified && courseQualified && englishQualified && peQualified;
        review.setReviewStatus(allQualified ? "1" : "2");
        review.setReviewDate(new Date());
        review.setReviewer("系统按版审核");

        StringBuilder opinion = new StringBuilder();
        opinion.append("[").append(creditSource).append("] ");
        if (requiredCredits == null)
        {
            opinion.append("快照未提供应修学分(总学分与分项皆空)，学分无法判定；");
        }
        else if (allQualified)
        {
            opinion.append("按版审核通过：学分达标").append(earned).append("/").append(required)
                   .append("，无不及格课程，英语/体育合格");
        }
        else
        {
            opinion.append("按版审核不通过：");
            if (!creditQualified) opinion.append("学分不达标(").append(earned).append("/").append(required).append(")；");
            if (!courseQualified) opinion.append("有").append(failCount).append("门不及格课程；");
            if (!englishQualified) opinion.append("英语课程未通过；");
            if (!peQualified) opinion.append("体育课程未通过；");
        }
        String breakdown = appendSectionBreakdown(studentId, sections);
        if (breakdown != null && !breakdown.isEmpty())
        {
            opinion.append(" 分项(按版)：").append(breakdown);
        }
        review.setReviewOpinion(opinion.toString());
        review.setStatus("0");
        review.setCreateTime(DateUtils.getNowDate());

        samGraduationReviewMapper.insertSamGraduationReview(review);
        log.info("学生[{}]毕业按版审核完成(snapshotId={})：{}", studentId, snapshotId, allQualified ? "通过" : "不通过");
        return review;
    }

    /**
     * F2 按版复核联动：委托跨模块查询，返回学生所属已发布方案的历史版本快照清单。
     */
    @Override
    public List<Map<String, Object>> planSnapshotsForStudent(Long studentId)
    {
        List<Map<String, Object>> list = samWarningDataMapper.selectSnapshotsByStudent(studentId);
        return list != null ? list : new ArrayList<>();
    }

    /**
     * 批量自动审核（S1：一键审核全年级/多学生）。
     * 每个学生独立执行审核并落库，单个失败不影响其他学生。
     *
     * @param studentIds 学生ID列表
     * @return 汇总结果（total/passed/rejected/failList）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchAutoReview(List<Long> studentIds)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> details = new ArrayList<>();
        int total = 0, passed = 0, rejected = 0;
        if (studentIds != null) {
            for (Long sid : studentIds) {
                if (sid == null) continue;
                total++;
                try {
                    SamGraduationReview r = autoReview(sid);
                    if ("1".equals(r.getReviewStatus())) passed++; else rejected++;
                    Map<String, Object> d = new LinkedHashMap<>();
                    d.put("studentId", sid);
                    d.put("reviewStatus", r.getReviewStatus());
                    d.put("reviewOpinion", r.getReviewOpinion());
                    details.add(d);
                } catch (Exception e) {
                    rejected++;
                    log.error("学生[{}]毕业审核异常", sid, e);
                    Map<String, Object> d = new LinkedHashMap<>();
                    d.put("studentId", sid);
                    d.put("reviewStatus", "error");
                    d.put("reviewOpinion", e.getMessage());
                    details.add(d);
                }
            }
        }
        result.put("total", total);
        result.put("passed", passed);
        result.put("rejected", rejected);
        result.put("details", details);
        log.info("毕业批量审核完成：共{}，通过{}，不通过{}", total, passed, rejected);
        return result;
    }

    /**
     * 按课程属性统计未通过门数；属性未治理时降级为课程名关键字。
     * 若学生既无属性标记课程也无关键字课程，返回 0（视为无该项要求）。
     */
    private Integer countFailByAttributeOrKeyword(Long studentId, String category, String keyword) {
        Integer tagged = samWarningDataMapper.countCoursesByCourseCategory(studentId, null, category);
        if (tagged != null && tagged > 0) {
            return samWarningDataMapper.countFailByCourseCategory(studentId, null, category);
        }
        Integer kwCourses = samWarningDataMapper.countCoursesByNameKeyword(studentId, null, keyword);
        if (kwCourses != null && kwCourses > 0) {
            return samWarningDataMapper.countFailByCourseNameKeyword(studentId, null, keyword);
        }
        return 0;
    }

    /**
     * 拼接培养方案学分结构分项达成情况（已获/要求）。
     */
    private String buildCreditSectionBreakdown(Long studentId, Long planId) {
        return appendSectionBreakdown(studentId, samWarningDataMapper.selectPlanCreditSections(planId));
    }

    /**
     * 拼接学分结构分项达成情况（已获实时 vs 要求）。要求分项可来自实时表或快照定格 JSON，
     * 两者结构一致（creditType/creditTypeName/requiredCredit），故共用此渲染。
     */
    private String appendSectionBreakdown(Long studentId, List<Map<String, Object>> sections) {
        if (sections == null || sections.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> s : sections) {
            String category = s.get("creditType") != null ? s.get("creditType").toString() : null;
            String name = s.get("creditTypeName") != null ? s.get("creditTypeName").toString() : category;
            double req = s.get("requiredCredit") != null ? Double.parseDouble(s.get("requiredCredit").toString()) : 0.0;
            Double e = samWarningDataMapper.sumEarnedCreditByCourseCategory(studentId, null, category);
            double earnedSec = e != null ? e : 0.0;
            sb.append(name).append(":").append(earnedSec).append("/").append(req)
              .append(earnedSec >= req ? "✓" : "✗").append(" ");
        }
        return sb.toString().trim();
    }

    /**
     * F2：解析快照定格的学分结构 JSON 为分项列表（元素含 creditType/creditTypeName/requiredCredit）。
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> parseSnapshotSections(Object json) {
        if (json == null) return new ArrayList<>();
        String s = json.toString().trim();
        if (s.isEmpty()) return new ArrayList<>();
        try {
            return SNAPSHOT_MAPPER.readValue(s, List.class);
        } catch (Exception e) {
            throw new ServiceException("方案版本快照学分结构 JSON 解析失败：" + e.getMessage());
        }
    }

    /**
     * 学生自助毕业预审（S4，只读，不落库）。
     * 复用 S1/S2 的判定口径，但产出结构化的分项达成明细、差距清单与预计结论，
     * 供学生门户「毕业预审」页展示；不写入 sam_graduation_review。
     */
    @Override
    public Map<String, Object> preReview(Long studentId)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        // 总学分：已获 vs 应修（培养方案优先，降级旧口径）
        Double earnedCredits = samWarningDataMapper.selectStudentEarnedCredits(studentId, null);
        Integer failCount = samWarningDataMapper.selectStudentFailCourseCount(studentId, null);
        Long planId = samWarningDataMapper.selectPlanIdByStudent(studentId);
        Double requiredCredits;
        String creditSource;
        if (planId != null) {
            Double planReq = samWarningDataMapper.selectPlanRequiredCredits(planId);
            if (planReq != null && planReq > 0) {
                requiredCredits = planReq;
                creditSource = "培养方案";
            } else {
                requiredCredits = samWarningDataMapper.selectStudentRequiredCredits(studentId, null);
                creditSource = "已修学分之和（方案未配置应修学分）";
            }
        } else {
            requiredCredits = samWarningDataMapper.selectStudentRequiredCredits(studentId, null);
            creditSource = "已修学分之和（无匹配培养方案）";
        }
        double earned = earnedCredits != null ? earnedCredits : 0.0;
        double required = requiredCredits != null ? requiredCredits : 0.0;
        boolean creditQualified = earned >= required;

        // 英语/体育分项
        Integer englishFail = countFailByAttributeOrKeyword(studentId, "FOREIGN_LANGUAGE", "英语");
        Integer peFail = countFailByAttributeOrKeyword(studentId, "PE", "体育");
        boolean courseQualified = failCount == null || failCount == 0;
        boolean englishQualified = englishFail == null || englishFail == 0;
        boolean peQualified = peFail == null || peFail == 0;

        // 概览
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("earnedCredits", earned);
        summary.put("requiredCredits", required);
        summary.put("creditGap", Math.max(0.0, required - earned));
        summary.put("creditPercent", required > 0 ? Math.min(100.0, Math.round(earned / required * 1000.0) / 10.0) : 100.0);
        summary.put("failCourseCount", failCount == null ? 0 : failCount);
        summary.put("creditSource", creditSource);
        result.put("summary", summary);

        // 分项达标情况（四项条件）
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(preReviewItem("总学分", creditQualified,
                "已获 " + earned + " / 应修 " + required + "（" + creditSource + "）"));
        items.add(preReviewItem("不及格课程", courseQualified,
                courseQualified ? "无不及格课程" : ("存在 " + failCount + " 门不及格课程")));
        items.add(preReviewItem("英语课程", englishQualified,
                englishQualified ? "英语类课程全部通过" : "存在未通过的英语类课程"));
        items.add(preReviewItem("体育课程", peQualified,
                peQualified ? "体育类课程全部通过" : "存在未通过的体育类课程"));
        result.put("items", items);

        // 培养方案学分结构分项（若可获取）
        List<Map<String, Object>> sections = new ArrayList<>();
        if (planId != null) {
            List<Map<String, Object>> planSections = samWarningDataMapper.selectPlanCreditSections(planId);
            if (planSections != null) {
                for (Map<String, Object> s : planSections) {
                    String category = s.get("creditType") != null ? s.get("creditType").toString() : null;
                    String name = s.get("creditTypeName") != null ? s.get("creditTypeName").toString() : category;
                    double reqSec = s.get("requiredCredit") != null ? Double.parseDouble(s.get("requiredCredit").toString()) : 0.0;
                    Double e = samWarningDataMapper.sumEarnedCreditByCourseCategory(studentId, null, category);
                    double earnedSec = e != null ? e : 0.0;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("creditType", category);
                    row.put("creditTypeName", name);
                    row.put("requiredCredit", reqSec);
                    row.put("earnedCredit", earnedSec);
                    row.put("qualified", earnedSec >= reqSec);
                    row.put("gap", Math.max(0.0, reqSec - earnedSec));
                    sections.add(row);
                }
            }
        }
        result.put("sections", sections);

        // 差距清单
        List<String> gaps = new ArrayList<>();
        if (!creditQualified) gaps.add("总学分还差 " + Math.round((required - earned) * 10.0) / 10.0 + " 学分");
        if (!courseQualified) gaps.add("尚有 " + failCount + " 门不及格课程需重修/补考");
        if (!englishQualified) gaps.add("英语类课程未全部通过");
        if (!peQualified) gaps.add("体育类课程未全部通过");
        for (Map<String, Object> row : sections) {
            if (Boolean.FALSE.equals(row.get("qualified"))) {
                gaps.add(row.get("creditTypeName") + "还差 " + row.get("gap") + " 学分");
            }
        }
        result.put("gaps", gaps);

        boolean willGraduate = creditQualified && courseQualified && englishQualified && peQualified;
        result.put("willGraduate", willGraduate);
        result.put("conclusion", willGraduate
                ? "按当前学业进展，预计满足毕业条件"
                : "按当前学业进展，预计暂不满足毕业条件，请关注差距清单");
        result.put("planId", planId);
        result.put("disclaimer", "本结果为系统自助预审，仅供参考，最终毕业资格以学校毕业审核为准");
        return result;
    }

    /** 构造预审分项项 */
    private Map<String, Object> preReviewItem(String name, boolean qualified, String detail) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("qualified", qualified);
        m.put("detail", detail);
        return m;
    }
}
