package com.yu.aem.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import com.yu.common.annotation.DataScope;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.aem.mapper.AemGradeRecordMapper;
import com.yu.aem.mapper.AemGradeReviewMapper;
import com.yu.aem.mapper.AemGpaAlgorithmConfigMapper;
import com.yu.aem.domain.AemGradeRecord;
import com.yu.aem.domain.AemGradeReview;
import com.yu.aem.domain.AemGradeImportResult;
import com.yu.aem.domain.AemGpaAlgorithmConfig;
import com.yu.aem.service.IAemGradeRecordService;
import com.yu.aem.service.IAemGradeWeightService;
import com.yu.aem.strategy.GpaStrategyFactory;
import com.yu.aem.strategy.IGpaCalculationStrategy;
import com.yu.common.utils.bean.FieldChange;
import com.yu.common.utils.bean.FieldDiffUtils;
import com.yu.system.service.IDataChangeAuditService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 成绩记录Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-11
 */
@Service
public class AemGradeRecordServiceImpl implements IAemGradeRecordService 
{
    @Autowired
    private AemGradeRecordMapper aemGradeRecordMapper;

    @Autowired
    private AemGradeReviewMapper aemGradeReviewMapper;

    @Autowired
    private AemGpaAlgorithmConfigMapper aemGpaAlgorithmConfigMapper;

    @Autowired
    private GpaStrategyFactory gpaStrategyFactory;

    /** A4：成绩权重配置（无配置时回退默认 30/70） */
    @Autowired
    private IAemGradeWeightService aemGradeWeightService;

    /** K1 合规③：字段级数据变更留痕服务（成绩属重要数据，修改须可追溯旧值/新值/操作人） */
    @Autowired
    private IDataChangeAuditService dataChangeAuditService;

    /** 成绩记录需留痕的业务字段（成绩/绩点/等级/通过/状态等，排除主键与审计列） */
    private static final Set<String> GRADE_TRACKED_FIELDS = new HashSet<>(Arrays.asList(
            "examType", "regularScore", "examScore", "totalScore", "gradePoint", "gradeLevel",
            "isPass", "isReviewed", "status", "submitStatus"));

    /** 成绩变更流水的实体类型标识（与表名一致，供审计查询归类） */
    private static final String GRADE_ENTITY_TYPE = "aem_grade_record";

    /** A5：成绩录入开放期控制（默认关闭，保持历史行为；开启后仅窗口内可录入/修改） */
    @org.springframework.beans.factory.annotation.Value("${aem.grade.entry.enabled:false}")
    private boolean entryEnabled;
    @org.springframework.beans.factory.annotation.Value("${aem.grade.entry.start:}")
    private String entryStart;
    @org.springframework.beans.factory.annotation.Value("${aem.grade.entry.end:}")
    private String entryEnd;

    /** 录入窗口时间格式 */
    private static final String ENTRY_PAT = "uuuu-MM-dd HH:mm:ss";

    /**
     * A5：录入开放期校验。未开启时直接放行；开启后必须配置合法的起止时间，且当前时间须在 [start,end] 内。
     */
    private void checkEntryWindow()
    {
        if (!entryEnabled)
        {
            return;
        }
        java.util.Date now = DateUtils.getNowDate();
        java.util.Date start = parseEntryTime(entryStart);
        java.util.Date end = parseEntryTime(entryEnd);
        if (start.after(end))
        {
            throw new ServiceException("成绩录入开放时间不能晚于截止时间");
        }
        if (now.before(start))
        {
            throw new ServiceException("成绩录入未开放，开放时间：" + entryStart);
        }
        if (now.after(end))
        {
            throw new ServiceException("成绩录入已截止（" + entryEnd + "），如需修改请走成绩复核流程");
        }
    }

    private java.util.Date parseEntryTime(String s)
    {
        if (s == null || s.trim().isEmpty())
        {
            throw new ServiceException("成绩录入时间配置不能为空");
        }
        try
        {
            java.time.LocalDateTime dateTime = java.time.LocalDateTime.parse(s.trim(),
                    java.time.format.DateTimeFormatter.ofPattern(ENTRY_PAT)
                            .withResolverStyle(java.time.format.ResolverStyle.STRICT));
            return java.util.Date.from(dateTime.atZone(java.time.ZoneId.systemDefault()).toInstant());
        }
        catch (java.time.format.DateTimeParseException e)
        {
            throw new ServiceException("成绩录入时间配置非法，应为 yyyy-MM-dd HH:mm:ss：" + s);
        }
    }

    @Override
    public java.util.Map<String, Object> getEntryWindowStatus()
    {
        java.util.Map<String, Object> map = new java.util.LinkedHashMap<>();
        map.put("enabled", entryEnabled);
        map.put("start", entryStart);
        map.put("end", entryEnd);
        if (!entryEnabled)
        {
            map.put("open", true);
            return map;
        }
        java.util.Date now = DateUtils.getNowDate();
        java.util.Date start = parseEntryTime(entryStart);
        java.util.Date end = parseEntryTime(entryEnd);
        if (start.after(end))
        {
            throw new ServiceException("成绩录入开放时间不能晚于截止时间");
        }
        map.put("open", !now.before(start) && !now.after(end));
        return map;
    }

    @Override
    public AemGradeRecord selectAemGradeRecordByGradeId(Long gradeId)
    {
        return aemGradeRecordMapper.selectAemGradeRecordByGradeId(gradeId);
    }

    @Override
    public AemGradeRecord selectAemGradeRecordDetail(Long gradeId)
    {
        AemGradeRecord record = aemGradeRecordMapper.selectAemGradeRecordByGradeId(gradeId);
        if (record == null)
        {
            return null;
        }
        AemGradeReview reviewQuery = new AemGradeReview();
        reviewQuery.setGradeId(gradeId);
        record.setReviews(aemGradeReviewMapper.selectAemGradeReviewList(reviewQuery));
        return record;
    }

    @Override
    @DataScope(deptAlias = "d", userAlias = "ss")
    public List<AemGradeRecord> selectAemGradeRecordList(AemGradeRecord aemGradeRecord)
    {
        return aemGradeRecordMapper.selectAemGradeRecordList(aemGradeRecord);
    }

    @Override
    public List<AemGradeRecord> selectAemGradeRecordListForPortal(AemGradeRecord aemGradeRecord)
    {
        // 门户端专供：sam_student 无 user_id 列，不能走 @DataScope(userAlias="ss")，否则学生查询直接 SQL 报错
        return aemGradeRecordMapper.selectAemGradeRecordListForPortal(aemGradeRecord);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertAemGradeRecord(AemGradeRecord aemGradeRecord)
    {
        // 数据范围校验：成绩分数必须在0-100范围内
        if (aemGradeRecord.getRegularScore() != null && (aemGradeRecord.getRegularScore() < 0 || aemGradeRecord.getRegularScore() > 100))
        {
            throw new ServiceException("平时成绩必须在0-100范围内");
        }
        if (aemGradeRecord.getExamScore() != null && (aemGradeRecord.getExamScore() < 0 || aemGradeRecord.getExamScore() > 100))
        {
            throw new ServiceException("考试成绩必须在0-100范围内");
        }
        if (aemGradeRecord.getTotalScore() != null && (aemGradeRecord.getTotalScore() < 0 || aemGradeRecord.getTotalScore() > 100))
        {
            throw new ServiceException("总成绩必须在0-100范围内");
        }
        // A5：录入开放期校验
        checkEntryWindow();
        // A5：新录入成绩默认未提交
        if (aemGradeRecord.getSubmitStatus() == null)
        {
            aemGradeRecord.setSubmitStatus("0");
        }
        aemGradeRecord.setCreateTime(DateUtils.getNowDate());
        return aemGradeRecordMapper.insertAemGradeRecord(aemGradeRecord);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateAemGradeRecord(AemGradeRecord aemGradeRecord)
    {
        // 状态校验：已复核的成绩记录不允许修改
        AemGradeRecord existing = aemGradeRecordMapper.selectAemGradeRecordByGradeId(aemGradeRecord.getGradeId());
        if (existing != null && "1".equals(existing.getIsReviewed()))
        {
            throw new ServiceException("已复核的成绩记录不允许修改");
        }
        // A5：提交/锁定状态守卫——已提交待审或已锁定的成绩不可直接改，须走复核流程
        if (existing != null && ("1".equals(existing.getSubmitStatus()) || "2".equals(existing.getSubmitStatus())))
        {
            throw new ServiceException("成绩已提交/锁定，不可直接修改，请通过成绩复核流程处理");
        }
        // A5：录入开放期校验
        checkEntryWindow();
        // 数据范围校验：成绩分数必须在0-100范围内
        if (aemGradeRecord.getRegularScore() != null && (aemGradeRecord.getRegularScore() < 0 || aemGradeRecord.getRegularScore() > 100))
        {
            throw new ServiceException("平时成绩必须在0-100范围内");
        }
        if (aemGradeRecord.getExamScore() != null && (aemGradeRecord.getExamScore() < 0 || aemGradeRecord.getExamScore() > 100))
        {
            throw new ServiceException("考试成绩必须在0-100范围内");
        }
        if (aemGradeRecord.getTotalScore() != null && (aemGradeRecord.getTotalScore() < 0 || aemGradeRecord.getTotalScore() > 100))
        {
            throw new ServiceException("总成绩必须在0-100范围内");
        }
        aemGradeRecord.setUpdateTime(DateUtils.getNowDate());
        int rows = aemGradeRecordMapper.updateAemGradeRecord(aemGradeRecord);
        // K1 合规③：修改成功后，在同一事务内比对旧值并写字段级变更流水（无差异则不写）
        if (rows > 0 && existing != null)
        {
            List<FieldChange> changes = FieldDiffUtils.diff(existing, aemGradeRecord, GRADE_TRACKED_FIELDS, null);
            dataChangeAuditService.recordDiff(GRADE_ENTITY_TYPE, "成绩记录",
                    String.valueOf(aemGradeRecord.getGradeId()), changes);
        }
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteAemGradeRecordByGradeId(Long gradeId)
    {
        // 级联删除复核子表，保证主子表数据一致性
        aemGradeReviewMapper.deleteByGradeId(gradeId);
        return aemGradeRecordMapper.deleteAemGradeRecordByGradeId(gradeId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteAemGradeRecordByGradeIds(Long[] gradeIds)
    {
        for (Long gradeId : gradeIds)
        {
            aemGradeReviewMapper.deleteByGradeId(gradeId);
        }
        return aemGradeRecordMapper.deleteAemGradeRecordByGradeIds(gradeIds);
    }

    @Override
    public Double calculateStudentGpa(Long studentId, Long semesterId, String algorithmCode)
    {
        IGpaCalculationStrategy strategy = getStrategy(algorithmCode);
        // 一次查询取出成绩及课程学分（JOIN tpm_course_library），避免N+1
        List<AemGradeRecord> records = aemGradeRecordMapper.selectByStudentAndSemester(studentId, semesterId);
        BigDecimal totalWeightedGpa = BigDecimal.ZERO;
        BigDecimal totalCredits = BigDecimal.ZERO;
        for (AemGradeRecord record : records)
        {
            if (record.getTotalScore() == null)
            {
                continue;
            }
            Double credit = record.getCredit();
            if (credit == null || credit <= 0)
            {
                continue;
            }
            double gpa = strategy.calculate(record.getTotalScore());
            BigDecimal gpaDecimal = new BigDecimal(Double.toString(gpa));
            BigDecimal creditDecimal = new BigDecimal(Double.toString(credit));
            totalWeightedGpa = totalWeightedGpa.add(gpaDecimal.multiply(creditDecimal));
            totalCredits = totalCredits.add(creditDecimal);
        }
        if (totalCredits.compareTo(BigDecimal.ZERO) == 0)
        {
            return 0.00;
        }
        return totalWeightedGpa.divide(totalCredits, 2, RoundingMode.HALF_UP).doubleValue();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchRecalculateGpa(Long semesterId, String algorithmCode)
    {
        IGpaCalculationStrategy strategy = getStrategy(algorithmCode);
        List<AemGradeRecord> records = aemGradeRecordMapper.selectBySemester(semesterId);
        if (records == null || records.isEmpty())
        {
            return;
        }
        for (AemGradeRecord record : records)
        {
            if (record.getTotalScore() != null)
            {
                record.setGradePoint(strategy.calculate(record.getTotalScore()));
                record.setGradeLevel(strategy.getGradeLevel(record.getTotalScore()));
            }
        }
        aemGradeRecordMapper.updateGradePointBatch(records);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AemGradeImportResult importGrade(List<AemGradeRecord> list, String operator, String algorithmCode)
    {
        if (list == null || list.isEmpty())
        {
            throw new ServiceException("导入数据不能为空");
        }
        IGpaCalculationStrategy strategy = getStrategy(algorithmCode);
        Date now = DateUtils.getNowDate();
        for (AemGradeRecord record : list)
        {
            // 必填校验
            if (record.getStudentId() == null || record.getCourseId() == null || record.getSemesterId() == null)
            {
                throw new ServiceException("存在学生ID/课程ID/学期ID为空的记录");
            }
            validateScore(record.getRegularScore(), "平时成绩");
            validateScore(record.getExamScore(), "考试成绩");
            // A4：总成绩为空时按配置权重计算（课程级 > 类别级 > 全局 > 默认 30/70）
            if (record.getTotalScore() == null)
            {
                double regular = record.getRegularScore() == null ? 0 : record.getRegularScore();
                double exam = record.getExamScore() == null ? 0 : record.getExamScore();
                double[] ratios = aemGradeWeightService.resolveRatios(record.getCourseId());
                double total = Math.round((regular * ratios[0] + exam * ratios[1]) * 100.0) / 100.0;
                record.setTotalScore(total);
            }
            validateScore(record.getTotalScore(), "总成绩");
            // 绩点/等级
            record.setGradePoint(strategy.calculate(record.getTotalScore()));
            record.setGradeLevel(strategy.getGradeLevel(record.getTotalScore()));
            record.setIsPass(record.getTotalScore() >= 60 ? "1" : "0");
            if (record.getExamType() == null || record.getExamType().isEmpty())
            {
                record.setExamType("0");
            }
            if (record.getIsReviewed() == null)
            {
                record.setIsReviewed("0");
            }
            if (record.getStatus() == null)
            {
                record.setStatus("0");
            }
            record.setCreateBy(operator);
            record.setCreateTime(now);
        }
        // 重复导入口径（已拍板）：未提交/已驳回的成绩覆盖，已提交待审/已锁定的保持原值。
        // 先在校验与算分之后剔除定稿行，再交给 batchInsert；SQL 侧同样有 if(...) 谓词兜底，
        // 两道防线缺一不可（查询与写入之间存在并发提交/锁定的窗口）。
        AemGradeImportResult result = new AemGradeImportResult();
        List<AemGradeRecord> editable = excludeFinalizedRecords(list, result);
        if (!editable.isEmpty())
        {
            result.setAffectedRows(aemGradeRecordMapper.batchInsert(editable));
        }
        return result;
    }

    /**
     * 剔除本次导入中「已提交待审(1)/已锁定(2)」的成绩行，并把被跳过的 Excel 行号记入 result。
     *
     * <p>按学期批量查一次定稿键（走 idx_grade_semester_course），不在循环里逐行查库。
     * 未命中定稿集合的行原样保留，保证「未提交/已驳回」仍可被重复导入覆盖。</p>
     *
     * @param list   已通过校验并算好分数/绩点的导入行
     * @param result 导入结果（回填跳过条数与行号）
     * @return 允许写入的行（可能为空）
     */
    private List<AemGradeRecord> excludeFinalizedRecords(List<AemGradeRecord> list, AemGradeImportResult result)
    {
        Set<Long> semesterIds = new LinkedHashSet<>();
        for (AemGradeRecord record : list)
        {
            semesterIds.add(record.getSemesterId());
        }
        Set<String> finalizedKeys = new HashSet<>();
        List<AemGradeRecord> finalized = aemGradeRecordMapper.selectLockedGradeKeys(new ArrayList<>(semesterIds));
        if (finalized != null)
        {
            for (AemGradeRecord record : finalized)
            {
                finalizedKeys.add(gradeKey(record));
            }
        }
        List<AemGradeRecord> editable = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++)
        {
            AemGradeRecord record = list.get(i);
            if (finalizedKeys.contains(gradeKey(record)))
            {
                // Excel 第 1 行是表头，列表下标 0 对应 Excel 第 2 行
                result.addSkippedRow(i + 2);
                continue;
            }
            editable.add(record);
        }
        result.setProcessed(editable.size());
        return editable;
    }

    /**
     * 成绩唯一键，列与唯一索引 uk_grade_scset 一致；exam_type 空值按正考 '0' 归一
     * （唯一索引不约束 NULL，但业务上二者同属一条成绩）。
     */
    private String gradeKey(AemGradeRecord record)
    {
        String examType = record.getExamType();
        if (examType == null || examType.isEmpty())
        {
            examType = "0";
        }
        return record.getStudentId() + "|" + record.getCourseId() + "|" + record.getSemesterId() + "|" + examType;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int submitGrade(Long[] gradeIds, String operator)
    {
        if (gradeIds == null || gradeIds.length == 0)
        {
            throw new ServiceException("请选择要提交的成绩记录");
        }
        return aemGradeRecordMapper.submitGradeBatch(gradeIds, operator, DateUtils.getNowDate());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int auditGrade(Long[] gradeIds, boolean approved, String operator)
    {
        if (gradeIds == null || gradeIds.length == 0)
        {
            throw new ServiceException("请选择要审核的成绩记录");
        }
        // 通过→锁定(2)；驳回→已驳回可改(3)
        String target = approved ? "2" : "3";
        return aemGradeRecordMapper.auditGradeBatch(gradeIds, target, operator, DateUtils.getNowDate());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int unlockGrade(Long[] gradeIds, String operator)
    {
        if (gradeIds == null || gradeIds.length == 0)
        {
            throw new ServiceException("请选择要解锁的成绩记录");
        }
        return aemGradeRecordMapper.unlockGradeBatch(gradeIds, operator, DateUtils.getNowDate());
    }

    /**
     * 分数范围校验
     */
    private void validateScore(Double score, String fieldName)
    {
        if (score != null && (score < 0 || score > 100))
        {
            throw new ServiceException(fieldName + "必须在0-100范围内，当前值：" + score);
        }
    }

    /**
     * 获取算法策略，空值时使用默认算法
     */
    private IGpaCalculationStrategy getStrategy(String algorithmCode)
    {
        if (algorithmCode == null || algorithmCode.isEmpty())
        {
            algorithmCode = getDefaultAlgorithmCode();
        }
        IGpaCalculationStrategy strategy = gpaStrategyFactory.getStrategy(algorithmCode);
        if (strategy == null)
        {
            throw new ServiceException("GPA算法不存在：" + algorithmCode);
        }
        return strategy;
    }

    /**
     * 获取默认算法代码
     */
    private String getDefaultAlgorithmCode()
    {
        AemGpaAlgorithmConfig config = aemGpaAlgorithmConfigMapper.selectDefaultAlgorithm();
        if (config != null && config.getAlgorithmCode() != null && !config.getAlgorithmCode().isEmpty())
        {
            return config.getAlgorithmCode();
        }
        return "CN_STANDARD";
    }
}
