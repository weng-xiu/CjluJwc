package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.annotation.BizMetric;
import com.yu.common.exception.ServiceException;
import com.yu.common.monitor.BizMetrics;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.core.cache.SelectionCacheManager;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.domain.dto.CourseSuggestion;
import com.yu.tpm.mapper.TpmCourseLibraryMapper;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmScheduleMapper;
import com.yu.tpm.mapper.TpmSelectionRoundMapper;
import com.yu.tpm.service.ITpmSelectionRuleService;
import com.yu.tpm.service.LotteryProgressListener;
import com.yu.brm.mapper.BrmTeacherMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.service.ITpmSelectionEnrollmentService;

/**
 * 选课名单Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-05-09
 */
@Service
public class TpmSelectionEnrollmentServiceImpl implements ITpmSelectionEnrollmentService 
{
    /** 默认学分上限（从配置读取） */
    @org.springframework.beans.factory.annotation.Value("${tpm.selection.maxCredits:30.0}")
    private double defaultMaxCredits;

    @Autowired
    private TpmSelectionEnrollmentMapper tpmSelectionEnrollmentMapper;

    @Autowired
    private TpmScheduleMapper tpmScheduleMapper;

    @Autowired
    private TpmCourseOfferingMapper tpmCourseOfferingMapper;

    @Autowired
    private TpmCourseLibraryMapper tpmCourseLibraryMapper;

    @Autowired
    private TpmSelectionRoundMapper tpmSelectionRoundMapper;

    @Autowired
    private BrmTeacherMapper brmTeacherMapper;

    @Autowired
    private SelectionCacheManager selectionCacheManager;

    @Autowired
    private ITpmSelectionRuleService tpmSelectionRuleService;

    /** Q3/P2 可观测性：超卖尝试埋点门面（写入 Micrometer，失败自行降级不影响主流程） */
    @Autowired
    private BizMetrics bizMetrics;

    @Override
    public TpmSelectionEnrollment selectTpmSelectionEnrollmentByEnrollId(Long enrollId)
    {
        return tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollId);
    }

    @Override
    public List<TpmSelectionEnrollment> selectTpmSelectionEnrollmentList(TpmSelectionEnrollment tpmSelectionEnrollment)
    {
        return tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentList(tpmSelectionEnrollment);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int insertTpmSelectionEnrollment(TpmSelectionEnrollment tpmSelectionEnrollment)
    {
        return SelectionEnrollmentWriteSupport.insert(tpmSelectionEnrollmentMapper, tpmCourseOfferingMapper,
                tpmSelectionEnrollment);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int updateTpmSelectionEnrollment(TpmSelectionEnrollment tpmSelectionEnrollment)
    {
        return SelectionEnrollmentWriteSupport.update(tpmSelectionEnrollmentMapper, tpmCourseOfferingMapper,
                tpmSelectionEnrollment);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteTpmSelectionEnrollmentByEnrollId(Long enrollId)
    {
        return SelectionEnrollmentWriteSupport.deleteById(tpmSelectionEnrollmentMapper, tpmCourseOfferingMapper,
                enrollId);
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public int deleteTpmSelectionEnrollmentByEnrollIds(Long[] enrollIds)
    {
        return SelectionEnrollmentWriteSupport.deleteByIds(tpmSelectionEnrollmentMapper, tpmCourseOfferingMapper,
                enrollIds);
    }

    /**
     * 检测选课冲突
     * 包括：时间冲突、学分超限、课程容量已满
     *
     * @param studentId        学生ID
     * @param courseOfferingId 待选开课ID
     * @param roundId          轮次ID
     * @return 冲突警告列表，为空表示无冲突
     */
    @Override
    public List<ConflictWarning> checkSelectionConflicts(Long studentId, Long courseOfferingId, Long roundId)
    {
        return SelectionConflictSupport.checkSelectionConflicts(tpmSelectionEnrollmentMapper, tpmScheduleMapper,
                tpmCourseOfferingMapper, tpmCourseLibraryMapper, tpmSelectionRuleService, defaultMaxCredits,
                studentId, courseOfferingId, roundId);
    }

    /**
     * 获取替代课程建议
     * 查找与待选课程相同课程代码的其他教学班，过滤掉时间冲突和已满的
     *
     * @param studentId        学生ID
     * @param courseOfferingId 待选开课ID
     * @param roundId          轮次ID
     * @return 替代课程建议列表
     */
    @Override
    public List<CourseSuggestion> getAlternativeCourses(Long studentId, Long courseOfferingId, Long roundId)
    {
        return SelectionSuggestionSupport.getAlternativeCourses(tpmSelectionEnrollmentMapper, tpmScheduleMapper,
                tpmCourseOfferingMapper, tpmCourseLibraryMapper, brmTeacherMapper, studentId, courseOfferingId,
                roundId);
    }

    /**
     * 带验证的选课
     * 流程：冲突检测 -> 原子占用名额（DB 条件更新） -> 保存选课记录 -> 清除缓存
     *
     * @param studentId        学生ID
     * @param courseOfferingId 开课ID
     * @param roundId          轮次ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    @BizMetric("selection")
    public AjaxResult enrollWithValidation(Long studentId, Long courseOfferingId, Long roundId)
    {
        // 保持既有口径：无志愿优先级
        return enrollWithValidation(studentId, courseOfferingId, roundId, null);
    }

    /**
     * F2-2：带志愿优先级的选课。priority 为志愿序号（1=第一志愿，越小越优先），
     * 供轮次采用 weighted 抽签模式时按志愿权重中签；为空则等同普通选课。
     */
    // T-1：控制器实际调用的是本 4 参重载，事务注解必须落在真正被执行的方法上，
    // 否则容量扣减、选课落库、异常回补三步不在同一事务内（历史缺陷）。
    // T-2：显式 rollbackFor，避免受检异常导致部分提交。
    @Transactional(rollbackFor = Exception.class)
    @Override
    @BizMetric("selection")
    public AjaxResult enrollWithValidation(Long studentId, Long courseOfferingId, Long roundId, Integer priority)
    {
        // 0. 校验轮次状态
        TpmSelectionRound round = tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(roundId);
        if (round == null)
        {
            return AjaxResult.error("选课轮次不存在");
        }
        String roundStatus = round.getRoundStatus();
        if (!"1".equals(roundStatus))
        {
            String statusDesc = "0".equals(roundStatus) ? "未开始" : "2".equals(roundStatus) ? "已结束" : "未知";
            return AjaxResult.error("选课轮次" + statusDesc + "，无法选课");
        }
        // 校验选课门数上限
        List<TpmSelectionEnrollment> enrolledList = tpmSelectionEnrollmentMapper.selectByStudentAndRound(studentId, roundId);
        if (round.getMaxCoursesPerStudent() != null && enrolledList != null
                && enrolledList.size() >= round.getMaxCoursesPerStudent())
        {
            return AjaxResult.error("已达到本轮次选课门数上限" + round.getMaxCoursesPerStudent() + "门");
        }

        // 1. 冲突检测
        List<ConflictWarning> conflicts = checkSelectionConflicts(studentId, courseOfferingId, roundId);
        if (!conflicts.isEmpty())
        {
            StringBuilder msg = new StringBuilder("选课失败，存在以下冲突：");
            for (ConflictWarning w : conflicts)
            {
                msg.append(w.getMessage()).append("；");
            }
            return AjaxResult.error(msg.toString());
        }

        // 2. 原子占用名额（T-3）：容量的唯一真相是 tpm_course_offering.enrolled_count。
        //    条件更新把「是否还有名额」与「占一个名额」压成一条语句，由 InnoDB 行锁串行化并发请求，
        //    不存在「先查后改」的窗口。原实现走 Redis DECR/INCR：进程崩在 DECR 与 INSERT 之间会
        //    永久少一个名额，键被清空或主从切换则会超卖，两边不一致时也判断不出谁对。
        if (tpmCourseOfferingMapper.occupySeat(courseOfferingId) == 0)
        {
            // 只在失败路径多查一次开课，用于区分「真的满了」与「开课不存在/容量未配置」
            TpmCourseOffering offering = tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(courseOfferingId);
            if (offering == null || offering.getMaxStudents() == null || offering.getMaxStudents() <= 0)
            {
                return AjaxResult.error("课程信息异常");
            }
            bizMetrics.recordOversell(); // P2 超卖尝试埋点
            return AjaxResult.error("课程已满，选课失败");
        }

        // 3. 保存选课记录。整个方法处在同一事务内：insert 抛错会连同上面占用的名额一起回滚，
        //    不需要 catch 里手工补偿（那条补偿在进程被杀时根本不会执行）。
        //    P-2：并发重复选课（双击/重试）由 DB 唯一键 uk_enroll_active 兜底拦下，
        //    这里把冲突异常翻成业务提示，但**必须继续抛出**——返回值会让事务提交，
        //    名额就跟着留下，变成「没选上课却少了一个名额」。
        TpmSelectionEnrollment enrollment = new TpmSelectionEnrollment();
        enrollment.setStudentId(studentId);
        enrollment.setCourseOfferingId(courseOfferingId);
        enrollment.setRoundId(roundId);
        enrollment.setSelectTime(new Date());
        enrollment.setResultStatus("1"); // 选中
        enrollment.setLotteryResult("0"); // 未抽签
        if (priority != null && priority > 0)
        {
            enrollment.setPriority(priority); // F2-2 志愿优先级
        }
        enrollment.setCreateTime(DateUtils.getNowDate());
        try
        {
            tpmSelectionEnrollmentMapper.insertTpmSelectionEnrollment(enrollment);
        }
        catch (DuplicateKeyException e)
        {
            // 唯一键 uk_enroll_active 命中：同一轮次同一学生同一开课已有在册/候补行。
            // 抛 ServiceException（RuntimeException）→ 事务回滚（连 occupySeat 一起），
            // 由 GlobalExceptionHandler 输出友好文案；不在这里返回 AjaxResult.error。
            throw new ServiceException("您已在本轮次选中该课程，请勿重复提交");
        }

        // 4. 清除学生选课缓存
        selectionCacheManager.clearStudentCache(studentId, roundId);

        return AjaxResult.success("选课成功");
    }

    /**
     * 执行抽签（超容量课程公平抽签）
     * 对轮次下所有超容量的开课，随机抽取学生至容量上限，未中签学生标记为落选
     *
     * @param roundId 轮次ID
     * @return 抽签结果统计
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Map<String, Object> runLottery(Long roundId)
    {
        return runLottery(roundId, null, LotteryProgressListener.NOOP);
    }

    /**
     * T6：执行抽签（可指定随机种子以支持结果复现审计）。
     * 相比旧实现新增：① 记录并复用随机种子，逐开课用 seed+offeringId 派生确定性随机序列，结果可复现；
     * ② 落选学生写入候补排名 waitlist_rank（按抽签顺序），供后续递补；
     * ③ 抽签完成后按报名表重算各开课已占名额（容量真相在 DB 列，不再回写 Redis）。
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Map<String, Object> runLottery(Long roundId, Long seed)
    {
        return runLottery(roundId, seed, LotteryProgressListener.NOOP);
    }

    /**
     * T-5/P-3：带进度回调的抽签实现。
     *
     * <p><b>事务边界不变</b>：整轮抽签仍在**单个事务**内（分块只切分 SQL 体积与锁粒度，不是提交边界）。
     * 进度回调写在另一个事务里（{@code TpmLotteryTaskServiceImpl} 标了 REQUIRES_NEW），
     * 因此外部能实时查到“跑到第几块”，而抽签本身仍然可以整体回滚。</p>
     *
     * <p><b>为什么三个重载都标 {@code @Transactional}</b>：短版入口内部自调用长版不会经过 Spring 代理，
     * 若只在长版上声明，从 {@link #runLottery(Long)} 进来的调用会彻底失去事务。三处同标后，
     * 无论从哪个入口进入（同步接口 / 异步任务），最外层都由代理开启事务。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    @BizMetric("lottery")
    public Map<String, Object> runLottery(Long roundId, Long seed, LotteryProgressListener listener)
    {
        return SelectionLotterySupport.runLottery(tpmSelectionRoundMapper, tpmSelectionEnrollmentMapper,
                tpmCourseOfferingMapper, roundId, seed, listener);
    }

    /**
     * T6：候补递补。当中签人数低于容量时，按候补排名顺序将落选学生递补为中签。
     * T-3：递补前先做一次 DB 条件更新占名额（occupySeat），占到才改记录；占不到说明名额被并发抢走，
     * 立即停止递补（剩余候补等下一次触发），不会出现“记录已递补、名额没占到”的越界。
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Map<String, Object> promoteWaitlist(Long offeringId)
    {
        return SelectionWaitlistSupport.promoteWaitlist(tpmSelectionEnrollmentMapper, tpmCourseOfferingMapper,
                selectionCacheManager, offeringId);
    }

    /**
     * 学生退课
     * 校验记录存在、当前为选中状态、轮次进行中；置为退课状态并释放 DB 名额（releaseSeat）
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public AjaxResult dropCourse(Long enrollId)
    {
        TpmSelectionEnrollment enrollment = tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollId);
        if (enrollment == null)
        {
            return AjaxResult.error("选课记录不存在");
        }
        if (!"1".equals(enrollment.getResultStatus()))
        {
            return AjaxResult.error("当前选课记录状态不允许退课");
        }
        TpmSelectionRound round = tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(enrollment.getRoundId());
        if (round == null)
        {
            return AjaxResult.error("选课轮次不存在");
        }
        // 轮次非进行中：仅抽签中签（lotteryResult=1）的学生可退课（用于触发候补递补闭环），其余不允许
        boolean admittedByLottery = "1".equals(enrollment.getLotteryResult());
        if (!"1".equals(round.getRoundStatus()) && !admittedByLottery)
        {
            return AjaxResult.error("选课轮次非进行中，不允许退课");
        }

        // 更新为退课状态
        // T-3 并发收口：状态判定不能留在 Java 侧。原先「读到 result_status='1' 就 update + releaseSeat」
        // 存在读改写窗口：同一记录被并发退课时两条请求都读到 '1'，各自释放一次名额，
        // enrolled_count 从此少于真实在册人数（releaseSeat 的 > 0 守卫只能防负数，防不住少计）。
        // 改成条件状态迁移后，只有把 '1' 迁到 '3' 的那一条返回 1，才允许释放名额。
        Date dropTime = new Date();
        if (tpmSelectionEnrollmentMapper.dropIfEnrolled(enrollId, dropTime) == 0)
        {
            return AjaxResult.error("当前选课记录状态不允许退课");
        }
        tpmCourseOfferingMapper.releaseSeat(enrollment.getCourseOfferingId());
        // 清除学生选课缓存
        selectionCacheManager.clearStudentCache(enrollment.getStudentId(), enrollment.getRoundId());

        // T6：抽签后中签学生退课释放的容量，自动触发候补递补
        if (admittedByLottery)
        {
            promoteWaitlist(enrollment.getCourseOfferingId());
        }

        return AjaxResult.success("退课成功");
    }

    /**
     * F2-2 退改选窗口：将学生已选课程改选为另一开课（保持选课门数不变）。
     * 仅当轮次开放退改选（allow_drop_adjust='1'）且当前时间处于 [dropAdjustStart, dropAdjustEnd] 窗口内时允许；
     * T-3：顺序为「冲突检测 → 占新名额 → 改记录 → 释放旧名额」。先占后放保证任何一步失败都由事务
     * 整体回滚，不会出现“旧名额已放、新名额没抢到”导致学生无课可上的中间态（原实现要先释放再抢，
     * 失败时靠 catch 反向补偿，补偿本身也可能抢不到）。
     *
     * @param enrollId      原选课记录ID
     * @param newOfferingId 目标开课ID
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public AjaxResult swapCourse(Long enrollId, Long newOfferingId)
    {
        TpmSelectionEnrollment enrollment = tpmSelectionEnrollmentMapper.selectTpmSelectionEnrollmentByEnrollId(enrollId);
        if (enrollment == null)
        {
            return AjaxResult.error("选课记录不存在");
        }
        if (!"1".equals(enrollment.getResultStatus()))
        {
            return AjaxResult.error("当前选课记录状态不允许改选");
        }
        if (newOfferingId == null || newOfferingId.equals(enrollment.getCourseOfferingId()))
        {
            return AjaxResult.error("请选择与原课程不同的目标课程");
        }
        TpmSelectionRound round = tpmSelectionRoundMapper.selectTpmSelectionRoundByRoundId(enrollment.getRoundId());
        if (round == null)
        {
            return AjaxResult.error("选课轮次不存在");
        }
        // 退改选窗口校验
        AjaxResult windowCheck = checkDropAdjustWindow(round);
        if (windowCheck != null)
        {
            return windowCheck;
        }

        Long oldOfferingId = enrollment.getCourseOfferingId();
        Long studentId = enrollment.getStudentId();
        Long roundId = enrollment.getRoundId();

        // 1. 新课程冲突检测（原记录尚未改动，冲突检测的口径与学生当前已选状态一致）
        List<ConflictWarning> conflicts = checkSelectionConflicts(studentId, newOfferingId, roundId);
        if (!conflicts.isEmpty())
        {
            StringBuilder msg = new StringBuilder("改选失败，新课程存在以下冲突：");
            for (ConflictWarning w : conflicts) { msg.append(w.getMessage()).append("；"); }
            return AjaxResult.error(msg.toString());
        }

        // 2. 先占新名额（DB 条件更新）。占不到时多查一次开课，区分「已满」与「开课不存在/容量未配置」
        if (tpmCourseOfferingMapper.occupySeat(newOfferingId) == 0)
        {
            TpmCourseOffering target = tpmCourseOfferingMapper.selectTpmCourseOfferingByOfferingId(newOfferingId);
            if (target == null || target.getMaxStudents() == null || target.getMaxStudents() <= 0)
            {
                return AjaxResult.error("目标课程信息异常");
            }
            bizMetrics.recordOversell(); // P2 超卖尝试埋点（改选抢已满课程）
            return AjaxResult.error("目标课程已满，改选失败");
        }

        // 3. 原地改指向目标开课，重置为未抽签选中
        // T-3 并发收口：迁移必须带「旧开课」栅栏。原先两条并发改选都会 occupySeat(新) 成功，
        // 随后各自 releaseSeat(旧)：新开课被占两次而记录只指过去一次，旧开课被释放两次，
        // 两边名额同时漂移。改不到说明记录已被另一路改走/退掉，把刚占到的名额当场归还
        // （仍在本事务内，与上面的 occupySeat 成对提交，净额为零）。
        Date swapTime = new Date();
        if (tpmSelectionEnrollmentMapper.swapIfEnrolled(enrollId, oldOfferingId, newOfferingId, swapTime) == 0)
        {
            tpmCourseOfferingMapper.releaseSeat(newOfferingId);
            return AjaxResult.error("当前选课记录状态不允许改选（可能已被并发操作处理）");
        }

        // 4. 记录已指向新课后释放旧名额；若本步或上一步抛错，整个事务回滚，新名额自动归还
        tpmCourseOfferingMapper.releaseSeat(oldOfferingId);

        selectionCacheManager.clearStudentCache(studentId, roundId);
        return AjaxResult.success("改选成功");
    }

    /**
     * 退改选窗口校验：返回 null 表示允许；否则返回错误结果。
     * 需轮次开放退改选（allow_drop_adjust='1'），且当前时间落在窗口区间（未配置起止则不限制时间）。
     */
    private AjaxResult checkDropAdjustWindow(TpmSelectionRound round)
    {
        if (!"1".equals(round.getAllowDropAdjust()))
        {
            return AjaxResult.error("本轮次未开放退改选窗口");
        }
        Date now = new Date();
        if (round.getDropAdjustStart() != null && now.before(round.getDropAdjustStart()))
        {
            return AjaxResult.error("退改选窗口尚未开始");
        }
        if (round.getDropAdjustEnd() != null && now.after(round.getDropAdjustEnd()))
        {
            return AjaxResult.error("退改选窗口已结束");
        }
        return null;
    }
}
