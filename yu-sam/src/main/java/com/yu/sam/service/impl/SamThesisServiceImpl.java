package com.yu.sam.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.domain.SamThesisProcess;
import com.yu.sam.domain.SamThesisTopic;
import com.yu.sam.mapper.SamStudentMapper;
import com.yu.sam.mapper.SamThesisMapper;
import com.yu.sam.mapper.SamThesisProcessMapper;
import com.yu.sam.mapper.SamThesisTopicMapper;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysTodo;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import org.springframework.context.ApplicationEventPublisher;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 毕业论文（设计）全过程Service实现
 *
 * <p>环节推进只由本服务的动作方法驱动（选题/提交/审核/查重/归档/抽检），每次动作均写入
 * sam_thesis_process 留痕；查重阈值可通过 sam.thesis.check-rate-limit 配置（默认 30%）。
 * 审核入口的越权校验由调用方（管理端权限字符、门户端指导教师身份）负责，本服务只保证状态机合法。</p>
 *
 * @author ruoyi
 * @date 2026-09-26
 */
@Service
public class SamThesisServiceImpl
{
    /** 论文阶段：选题 */
    public static final String STAGE_TOPIC = "1";

    /** 论文阶段：开题 */
    public static final String STAGE_PROPOSAL = "2";

    /** 论文阶段：中期检查 */
    public static final String STAGE_MIDTERM = "3";

    /** 论文阶段：查重 */
    public static final String STAGE_CHECK = "4";

    /** 论文阶段：答辩 */
    public static final String STAGE_DEFENSE = "5";

    /** 论文阶段：成绩归档 */
    public static final String STAGE_ARCHIVE = "6";

    /** 阶段状态：待处理 */
    public static final String ST_PENDING = "0";

    /** 阶段状态：审核中 */
    public static final String ST_AUDITING = "1";

    /** 阶段状态：通过 */
    public static final String ST_PASSED = "2";

    /** 阶段状态：驳回 */
    public static final String ST_REJECTED = "3";

    private static final Logger log = LoggerFactory.getLogger(SamThesisServiceImpl.class);

    @Autowired
    private SamThesisMapper samThesisMapper;

    @Autowired
    private SamThesisProcessMapper samThesisProcessMapper;

    @Autowired
    private SamThesisTopicMapper samThesisTopicMapper;

    @Autowired
    private SamStudentMapper samStudentMapper;

    @Autowired
    private SysMessageServiceImpl sysMessageService;

    @Autowired
    private SysTodoServiceImpl sysTodoService;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private SysUserServiceImpl sysUserService;

    /** 查重达标阈值（重复率不高于该值视为达标） */
    @Value("${sam.thesis.check-rate-limit:30}")
    private double checkRateLimit;

    public SamThesis selectSamThesisByThesisId(Long thesisId)
    {
        return samThesisMapper.selectSamThesisByThesisId(thesisId);
    }

    public List<SamThesis> selectSamThesisList(SamThesis samThesis)
    {
        return samThesisMapper.selectSamThesisList(samThesis);
    }

    public SamThesis selectDetailWithProcess(Long thesisId)
    {
        SamThesis thesis = samThesisMapper.selectSamThesisByThesisId(thesisId);
        if (thesis != null)
        {
            thesis.setProcesses(samThesisProcessMapper.selectByThesisId(thesisId));
        }
        return thesis;
    }

    public SamThesis selectByStudentAndYear(Long studentId, String planYear)
    {
        return samThesisMapper.selectByStudentAndYear(studentId, planYear);
    }

    public SamThesis selectLatestByStudentId(Long studentId)
    {
        return samThesisMapper.selectLatestByStudentId(studentId);
    }

    public List<SamThesisProcess> selectProcessByThesisId(Long thesisId)
    {
        return samThesisProcessMapper.selectByThesisId(thesisId);
    }

    /**
     * 管理员代建论文档案（允许自拟题目，不走选题库名额时也保留题目快照）。
     */
    @Transactional(rollbackFor = Exception.class)
    public int insertSamThesis(SamThesis samThesis)
    {
        if (samThesis.getStudentId() == null || StringUtils.isEmpty(samThesis.getPlanYear()))
        {
            throw new ServiceException("学生与届别不能为空");
        }
        if (samThesisMapper.selectByStudentAndYear(samThesis.getStudentId(), samThesis.getPlanYear()) != null)
        {
            throw new ServiceException("该生 " + samThesis.getPlanYear() + " 届论文档案已存在，请直接修改");
        }
        if (samThesis.getTopicId() != null)
        {
            SamThesisTopic topic = samThesisTopicMapper.selectSamThesisTopicByTopicId(samThesis.getTopicId());
            if (topic == null)
            {
                throw new ServiceException("所选选题不存在");
            }
            if (samThesisTopicMapper.occupyTopic(topic.getTopicId()) == 0)
            {
                throw new ServiceException("选题《" + topic.getTopicName() + "》名额已满");
            }
            samThesis.setTopicName(topic.getTopicName());
            if (StringUtils.isEmpty(samThesis.getAdvisor()))
            {
                samThesis.setAdvisor(topic.getAdvisor());
                samThesis.setAdvisorName(topic.getAdvisorName());
            }
        }
        if (StringUtils.isEmpty(samThesis.getTopicName()))
        {
            throw new ServiceException("论文题目不能为空");
        }
        samThesis.setCurrentStage(StringUtils.isNotEmpty(samThesis.getCurrentStage()) ? samThesis.getCurrentStage() : STAGE_PROPOSAL);
        samThesis.setStageStatus(StringUtils.isNotEmpty(samThesis.getStageStatus()) ? samThesis.getStageStatus() : ST_PENDING);
        samThesis.setIsQualified(StringUtils.isNotEmpty(samThesis.getIsQualified()) ? samThesis.getIsQualified() : "0");
        samThesis.setSampleStatus(StringUtils.isNotEmpty(samThesis.getSampleStatus()) ? samThesis.getSampleStatus() : "0");
        samThesis.setStatus(StringUtils.isNotEmpty(samThesis.getStatus()) ? samThesis.getStatus() : "0");
        samThesis.setCreateTime(DateUtils.getNowDate());
        int rows = samThesisMapper.insertSamThesis(samThesis);
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, samThesis, STAGE_TOPIC, "record", "论文建档", "由 " + samThesis.getCreateBy() + " 登记论文档案：《"
                + samThesis.getTopicName() + "》", null, "1", null, samThesis.getRemark(), samThesis.getCreateBy());
        return rows;
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateSamThesis(SamThesis samThesis)
    {
        SamThesis exist = samThesisMapper.selectSamThesisByThesisId(samThesis.getThesisId());
        if (exist == null)
        {
            throw new ServiceException("论文档案不存在");
        }
        samThesis.setUpdateTime(DateUtils.getNowDate());
        return samThesisMapper.updateSamThesis(samThesis);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteSamThesisByThesisIds(Long[] thesisIds)
    {
        if (thesisIds == null || thesisIds.length == 0)
        {
            return 0;
        }
        for (Long id : thesisIds)
        {
            SamThesis thesis = samThesisMapper.selectSamThesisByThesisId(id);
            if (thesis != null && thesis.getTopicId() != null)
            {
                samThesisTopicMapper.releaseTopic(thesis.getTopicId());
            }
        }
        samThesisProcessMapper.deleteByThesisIds(thesisIds);
        return samThesisMapper.deleteSamThesisByThesisIds(thesisIds);
    }

    /**
     * 学生选题：题目须处于可选题状态且名额未满，成功后进入开题环节。
     */
    @Transactional(rollbackFor = Exception.class)
    public SamThesis chooseTopic(Long studentId, Long topicId, String operator)
    {
        SamStudent student = samStudentMapper.selectSamStudentByStudentId(studentId);
        if (student == null)
        {
            throw new ServiceException("学籍信息不存在，无法选题");
        }
        SamThesisTopic topic = samThesisTopicMapper.selectSamThesisTopicByTopicId(topicId);
        if (topic == null)
        {
            throw new ServiceException("选题不存在或已删除");
        }
        if (!"1".equals(topic.getStatus()))
        {
            throw new ServiceException("选题《" + topic.getTopicName() + "》当前不可选（未审核通过或已下架）");
        }
        if (samThesisMapper.selectByStudentAndYear(studentId, topic.getPlanYear()) != null)
        {
            throw new ServiceException("您在本届已选题，如需更换请联系指导教师");
        }
        if (samThesisTopicMapper.occupyTopic(topicId) == 0)
        {
            throw new ServiceException("选题《" + topic.getTopicName() + "》名额已满，请另选其他题目");
        }

        SamThesis thesis = new SamThesis();
        thesis.setPlanYear(topic.getPlanYear());
        thesis.setStudentId(studentId);
        thesis.setTopicId(topicId);
        thesis.setTopicName(topic.getTopicName());
        thesis.setAdvisor(topic.getAdvisor());
        thesis.setAdvisorName(topic.getAdvisorName());
        thesis.setCurrentStage(STAGE_PROPOSAL);
        thesis.setStageStatus(ST_PENDING);
        thesis.setIsQualified("0");
        thesis.setSampleStatus("0");
        thesis.setStatus("0");
        thesis.setCreateBy(operator);
        thesis.setCreateTime(DateUtils.getNowDate());
        thesis.setRemark("学生自主选题");
        samThesisMapper.insertSamThesis(thesis);

        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, STAGE_TOPIC, "record", "选题确认", "学生选题成功：《" + topic.getTopicName()
                + "》，指导教师 " + StringUtils.nvl(topic.getAdvisorName(), "未指定"), null, "1", null, null, operator);

        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, operator, "毕业论文选题成功",
                "您已选定《" + topic.getTopicName() + "》，请按学院要求提交开题报告。", thesis.getThesisId(), false);
        return thesis;
    }

    /**
     * 学生提交环节材料，提交后进入待审核状态并给指导教师推送待办。
     */
    @Transactional(rollbackFor = Exception.class)
    public int submitStage(Long thesisId, String stage, String title, String content, String attachment, String operator)
    {
        SamThesis thesis = SamThesisStageSupport.requireThesis(samThesisMapper, thesisId);
        if (!stage.equals(thesis.getCurrentStage()))
        {
            throw new ServiceException("当前环节为" + SamThesisStageSupport.stageName(thesis.getCurrentStage()) + "，不能提交" + SamThesisStageSupport.stageName(stage) + "材料");
        }
        if (!STAGE_PROPOSAL.equals(stage) && !STAGE_MIDTERM.equals(stage) && !STAGE_DEFENSE.equals(stage))
        {
            throw new ServiceException(SamThesisStageSupport.stageName(stage) + "环节由教师或管理员登记结果，学生无需提交");
        }
        if (ST_AUDITING.equals(thesis.getStageStatus()))
        {
            throw new ServiceException(SamThesisStageSupport.stageName(stage) + "材料已提交，正在等待审核");
        }
        if (StringUtils.isBlank(content) && StringUtils.isBlank(attachment))
        {
            throw new ServiceException("请填写提交说明或上传材料附件");
        }
        SamThesis update = new SamThesis();
        update.setThesisId(thesisId);
        update.setStageStatus(ST_AUDITING);
        update.setUpdateBy(operator);
        update.setUpdateTime(DateUtils.getNowDate());
        int rows = samThesisMapper.updateSamThesis(update);
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, stage, "submit", StringUtils.nvl(title, SamThesisStageSupport.stageName(stage) + "材料"), content, attachment,
                "2", null, null, operator);
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, thesis.getAdvisor(), "毕业论文" + SamThesisStageSupport.stageName(stage) + "材料待审核",
                "学生论文《" + thesis.getTopicName() + "》已提交" + SamThesisStageSupport.stageName(stage) + "材料，请及时审核。", thesisId, true);
        return rows;
    }

    /**
     * 环节审核：通过推进到下一环节，不通过置为已退回并由学生重新提交。
     */
    @Transactional(rollbackFor = Exception.class)
    public int auditStage(Long thesisId, String stage, boolean pass, Double score, String opinion, String operator)
    {
        SamThesis thesis = SamThesisStageSupport.requireThesis(samThesisMapper, thesisId);
        if (!stage.equals(thesis.getCurrentStage()))
        {
            throw new ServiceException("当前环节为" + SamThesisStageSupport.stageName(thesis.getCurrentStage()) + "，不能审核" + SamThesisStageSupport.stageName(stage));
        }
        if (!ST_AUDITING.equals(thesis.getStageStatus()))
        {
            throw new ServiceException(SamThesisStageSupport.stageName(stage) + "环节当前不可审核");
        }
        if (STAGE_ARCHIVE.equals(stage))
        {
            throw new ServiceException("成绩归档请使用归档功能");
        }
        SamThesis update = new SamThesis();
        update.setThesisId(thesisId);
        update.setUpdateBy(operator);
        update.setUpdateTime(DateUtils.getNowDate());
        if (pass)
        {
            update.setCurrentStage(SamThesisStageSupport.nextStage(stage));
            update.setStageStatus(ST_PENDING);
            if (STAGE_DEFENSE.equals(stage) && score != null)
            {
                update.setDefenseScore(score);
            }
        }
        else
        {
            update.setStageStatus(ST_REJECTED);
        }
        int rows = samThesisMapper.updateSamThesis(update);
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, stage, "audit", SamThesisStageSupport.stageName(stage) + "审核", null, null, pass ? "1" : "0", score, opinion, operator);
        SamThesisNotifySupport.finishTodo(sysUserService, sysTodoService, thesisId, thesis.getAdvisor());
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, SamThesisStageSupport.studentLoginName(samStudentMapper, sysUserService, thesis), "毕业论文" + SamThesisStageSupport.stageName(stage) + (pass ? "已通过" : "被退回"),
                "论文《" + thesis.getTopicName() + "》" + SamThesisStageSupport.stageName(stage)
                        + (pass ? "审核通过，请进入" + SamThesisStageSupport.stageName(SamThesisStageSupport.nextStage(stage)) + "环节。"
                                : "审核退回：" + StringUtils.nvl(opinion, "请按审核意见修改后重新提交")),
                thesisId, false);
        log.info("论文[{}]环节[{}]审核{}，操作人{}", thesisId, stage, pass ? "通过" : "退回", operator);
        return rows;
    }

    /**
     * 查重登记：重复率不高于阈值判达标并进入答辩环节，否则退回修改。
     */
    @Transactional(rollbackFor = Exception.class)
    public int recordCheck(Long thesisId, Double checkRate, String attachment, String opinion, String operator)
    {
        SamThesis thesis = SamThesisStageSupport.requireThesis(samThesisMapper, thesisId);
        if (!STAGE_CHECK.equals(thesis.getCurrentStage()))
        {
            throw new ServiceException("当前环节为" + SamThesisStageSupport.stageName(thesis.getCurrentStage()) + "，不可登记查重结果");
        }
        if (checkRate == null || checkRate < 0 || checkRate > 100)
        {
            throw new ServiceException("查重率须为 0—100 之间的百分数");
        }
        boolean pass = checkRate <= checkRateLimit;
        SamThesis update = new SamThesis();
        update.setThesisId(thesisId);
        update.setCheckRate(checkRate);
        update.setCheckPass(pass ? "1" : "0");
        update.setCurrentStage(pass ? STAGE_DEFENSE : thesis.getCurrentStage());
        update.setStageStatus(pass ? ST_PENDING : ST_REJECTED);
        update.setUpdateBy(operator);
        update.setUpdateTime(DateUtils.getNowDate());
        int rows = samThesisMapper.updateSamThesis(update);
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, STAGE_CHECK, "record", "查重结果登记",
                "重复率 " + checkRate + "%，阈值 " + checkRateLimit + "%，判定" + (pass ? "达标" : "不达标"),
                attachment, pass ? "1" : "0", checkRate, opinion, operator);
        SamThesisNotifySupport.finishTodo(sysUserService, sysTodoService, thesisId, thesis.getAdvisor());
        String detail = "论文《" + thesis.getTopicName() + "》查重结果：重复率 " + checkRate + "%（阈值 " + checkRateLimit
                + "%），" + (pass ? "达标，进入答辩环节。" : "未达标，请修改后由指导教师重新登记查重结果。");
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, SamThesisStageSupport.studentLoginName(samStudentMapper, sysUserService, thesis), "毕业论文查重结果", detail, thesisId, false);
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, thesis.getAdvisor(), "毕业论文查重结果已登记", detail, thesisId, false);
        return rows;
    }

    /**
     * 成绩归档：折算等级并给出合格结论（总评≥60 且查重达标），供学位审核论文分项使用。
     */
    @Transactional(rollbackFor = Exception.class)
    public int archiveGrade(Long thesisId, Double totalScore, Double defenseScore, String opinion, String operator)
    {
        SamThesis thesis = SamThesisStageSupport.requireThesis(samThesisMapper, thesisId);
        if (!STAGE_ARCHIVE.equals(thesis.getCurrentStage()))
        {
            throw new ServiceException("论文尚未完成答辩环节审核，不能归档成绩");
        }
        if (totalScore == null || totalScore < 0 || totalScore > 100)
        {
            throw new ServiceException("总评成绩须为 0—100 之间的分数");
        }
        boolean qualified = totalScore >= 60 && !"0".equals(thesis.getCheckPass());
        SamThesis update = new SamThesis();
        update.setThesisId(thesisId);
        update.setTotalScore(totalScore);
        if (defenseScore != null)
        {
            update.setDefenseScore(defenseScore);
        }
        update.setGradeLevel(SamThesisStageSupport.gradeLevelOf(totalScore));
        update.setIsQualified(qualified ? "1" : "0");
        update.setCurrentStage(STAGE_ARCHIVE);
        update.setStageStatus(ST_PASSED);
        update.setArchiveTime(DateUtils.getNowDate());
        update.setUpdateBy(operator);
        update.setUpdateTime(DateUtils.getNowDate());
        int rows = samThesisMapper.updateSamThesis(update);
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, STAGE_ARCHIVE, "record", "成绩归档",
                "总评 " + totalScore + " 分（" + SamThesisStageSupport.gradeName(update.getGradeLevel()) + "），查重"
                        + (qualified ? "达标" : "未达标或成绩不及格") + "，论文结论：" + (qualified ? "合格" : "不合格"),
                null, qualified ? "1" : "0", totalScore, opinion, operator);
        SamThesisNotifySupport.finishTodo(sysUserService, sysTodoService, thesisId, thesis.getAdvisor());
        String archiveTip = "论文《" + thesis.getTopicName() + "》总评 " + totalScore + " 分（"
                + SamThesisStageSupport.gradeName(update.getGradeLevel()) + "），结论：" + (qualified ? "合格" : "不合格")
                + (qualified ? "。" : "（总评须≥60 且查重达标）");
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, SamThesisStageSupport.studentLoginName(samStudentMapper, sysUserService, thesis), "毕业论文成绩已归档", archiveTip, thesisId, false);
        SamThesisNotifySupport.notifyUser(sysUserService, sysTodoService, eventPublisher, thesis.getAdvisor(), "毕业论文成绩已归档", archiveTip, thesisId, false);
        log.info("论文[{}]成绩归档：{}，合格={}", thesisId, totalScore, qualified);
        return rows;
    }

    /**
     * 抽检状态维护：回填抽检不合格时同步撤回合格结论。
     */
    @Transactional(rollbackFor = Exception.class)
    public int markSample(Long thesisId, String sampleStatus, String opinion, String operator)
    {
        SamThesis thesis = SamThesisStageSupport.requireThesis(samThesisMapper, thesisId);
        if (!"1".equals(sampleStatus) && !"2".equals(sampleStatus) && !"3".equals(sampleStatus))
        {
            throw new ServiceException("抽检状态不合法");
        }
        SamThesis update = new SamThesis();
        update.setThesisId(thesisId);
        update.setSampleStatus(sampleStatus);
        update.setUpdateBy(operator);
        update.setUpdateTime(DateUtils.getNowDate());
        if ("3".equals(sampleStatus))
        {
            update.setIsQualified("0");
        }
        int rows = samThesisMapper.updateSamThesis(update);
        String statusName = "1".equals(sampleStatus) ? "已送抽检" : "2".equals(sampleStatus) ? "抽检合格" : "抽检不合格";
        SamThesisNotifySupport.recordProcess(samThesisProcessMapper, sysUserService, thesis, thesis.getCurrentStage(), "record", "抽检状态变更", "抽检状态：" + statusName,
                null, "3".equals(sampleStatus) ? "0" : "1", null, opinion, operator);
        return rows;
    }

    public Map<String, Object> statSummary(SamThesis samThesis)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", samThesisMapper.statSummary(samThesis));
        result.put("stages", samThesisMapper.statByStage(samThesis));
        result.put("checkRateLimit", checkRateLimit);
        return result;
    }
}
