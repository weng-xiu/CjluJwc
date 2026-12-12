package com.yu.tpm.service.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.mapper.TpmCourseOfferingMapper;
import com.yu.tpm.mapper.TpmSelectionEnrollmentMapper;
import com.yu.tpm.mapper.TpmSelectionRoundMapper;
import com.yu.tpm.service.LotteryProgressListener;

/**
 * 超容量公平抽签（A-9：从 {@link TpmSelectionEnrollmentServiceImpl} 拆出）。
 *
 * @author yu
 */
final class SelectionLotterySupport
{
    /**
     * P-3：抽签结果批量落库的分块行数。
     * 仅限制单条 SQL 的体积与锁持有粒度，**不是分段提交边界**——抽签必须整体原子，
     * 中途失败要能全量回滚后重抽，拆成多段独立事务会留下「部分中签、部分未抽签」的半成品。
     */
    static final int LOTTERY_UPDATE_CHUNK = 500;

    private SelectionLotterySupport()
    {
    }

    /**
     * T-5/P-3：带进度回调的抽签实现。
     *
     * <p><b>事务边界不变</b>：整轮抽签仍在**单个事务**内（分块只切分 SQL 体积与锁粒度，不是提交边界）。
     * 进度回调写在另一个事务里（{@code TpmLotteryTaskServiceImpl} 标了 REQUIRES_NEW），
     * 因此外部能实时查到“跑到第几块”，而抽签本身仍然可以整体回滚。</p>
     */
    static Map<String, Object> runLottery(TpmSelectionRoundMapper roundMapper,
            TpmSelectionEnrollmentMapper enrollmentMapper, TpmCourseOfferingMapper offeringMapper, Long roundId,
            Long seed, LotteryProgressListener listener)
    {
        Map<String, Object> result = new HashMap<>();
        TpmSelectionRound round = roundMapper.selectTpmSelectionRoundByRoundId(roundId);
        if (round == null)
        {
            // T-5：异步执行方靠 success 区分“软失败”与“0 条可抽”，不能只靠 message 字符串
            result.put("success", false);
            result.put("message", "轮次不存在");
            return result;
        }
        // T-4 幂等闸门：抽签是轮次级全量重算，只允许在“进行中(1)”的轮次执行；
        // 抽签成功后轮次将被置为已结束(2)，重复点击/前端重试/任务重跑一律被状态机挡住，
        // 不会对已产生的中签结果重新洗牌覆盖（学生已按结果缴费排课的事故形态）。
        if (!"1".equals(round.getRoundStatus()))
        {
            result.put("success", false);
            result.put("message", "轮次当前状态不允许抽签（仅进行中可抽签，已结束请先重置轮次状态）");
            return result;
        }
        // 查询轮次下所有选课记录（状态为已选但未抽签的）
        TpmSelectionEnrollment query = new TpmSelectionEnrollment();
        query.setRoundId(roundId);
        query.setResultStatus("1"); // 选中状态
        // T-4 幂等：只纳入 lottery_result='0'（未抽签）的记录，
        // 即使状态闸门被绕过（如手工改回进行中），已中签/已落选的记录也不会被重新洗牌。
        query.setLotteryResult("0");
        List<TpmSelectionEnrollment> allEnrollments = enrollmentMapper.selectTpmSelectionEnrollmentList(query);

        if (allEnrollments == null || allEnrollments.isEmpty())
        {
            // 无待抽签记录不是失败：任务成功结束，统计全为 0（前端展示“本次无需抽签”）
            result.put("success", true);
            result.put("lotteryCourses", 0);
            result.put("successCount", 0);
            result.put("failCount", 0);
            result.put("message", "无选课记录需要抽签");
            return result;
        }

        // 随机种子：为空则以当前毫秒生成，保证可复现（记录到轮次）
        long effectiveSeed = (seed != null) ? seed : System.currentTimeMillis();

        // 按开课ID分组
        Map<Long, List<TpmSelectionEnrollment>> offeringMap = allEnrollments.stream()
                .collect(Collectors.groupingBy(TpmSelectionEnrollment::getCourseOfferingId));

        int lotteryCount = 0;
        int successCount = 0;
        int failCount = 0;
        List<TpmSelectionEnrollment> toUpdate = new ArrayList<>();

        for (Map.Entry<Long, List<TpmSelectionEnrollment>> entry : offeringMap.entrySet())
        {
            Long offeringId = entry.getKey();
            List<TpmSelectionEnrollment> enrollments = entry.getValue();

            // 获取开课容量
            TpmCourseOffering offering = offeringMapper.selectTpmCourseOfferingByOfferingId(offeringId);
            if (offering == null || offering.getMaxStudents() == null)
            {
                continue;
            }
            int maxCapacity = offering.getMaxStudents();

            // F2-2 弹性扩容：超容量且开启弹性时，按步长扩容至上限（不超过实际超出人数），缓解热门课容量紧张
            if (isElasticEnabled(offering) && enrollments.size() > maxCapacity)
            {
                int added = computeElasticAdd(offering, enrollments.size() - maxCapacity);
                if (added > 0)
                {
                    maxCapacity += added;
                    offering.setMaxStudents(maxCapacity);
                    offeringMapper.updateTpmCourseOffering(offering);
                }
            }

            // 如果未超容量，全部中签
            if (enrollments.size() <= maxCapacity)
            {
                for (TpmSelectionEnrollment e : enrollments)
                {
                    e.setLotteryResult("1"); // 中签
                    e.setResultStatus("1");  // 选中
                    e.setWaitlistRank(null);
                    toUpdate.add(e);
                    successCount++;
                }
                continue;
            }

            // 超容量，执行确定性抽签：
            //  - weighted 模式（F2-2）：先按志愿优先级排序，同志愿内用 seed 派生随机序列，优先级高者优先中签
            //  - random/默认（T6）：整体用 seed+offeringId 派生随机序列公平洗牌，同种子同结果可复现、可审计
            if ("weighted".equals(round.getLotteryMode()))
            {
                orderForWeightedLottery(enrollments, effectiveSeed, offeringId);
            }
            else
            {
                Collections.shuffle(enrollments, new java.util.Random(effectiveSeed + offeringId));
            }
            lotteryCount++;

            for (int i = 0; i < enrollments.size(); i++)
            {
                TpmSelectionEnrollment e = enrollments.get(i);
                if (i < maxCapacity)
                {
                    e.setLotteryResult("1"); // 中签
                    e.setResultStatus("1");  // 选中
                    e.setWaitlistRank(null);
                    successCount++;
                }
                else
                {
                    e.setLotteryResult("2"); // 落选
                    e.setResultStatus("2");  // 未选中
                    e.setWaitlistRank(i - maxCapacity + 1); // 候补排名：1 为最优递补
                    failCount++;
                }
                toUpdate.add(e);
            }
        }

        // P-3：批量落库。原实现逐行 updateTpmSelectionEnrollment，单轮抽签要发 N 次 DB 往返
        // （备份库实测该轮 13957 条选课记录），每次一条 SQL 各自往返与加锁，耗时线性放大。
        // 改为按块切片，每块一条 CASE WHEN 同时更新 lottery_result / result_status / waitlist_rank。
        // toUpdate 为空时不调用 Mapper：空列表会拼出 `case enroll_id end` 这种非法 SQL。
        Date lotteryUpdateTime = new Date();
        int total = toUpdate.size();
        LotteryProgressListener progress = listener == null ? LotteryProgressListener.NOOP : listener;
        // 先把总数写给任务表：第一块还没落完时前端就能显示 0/N，而不是一片空白
        progress.onProgress(0, total, successCount, failCount);
        for (int from = 0; from < total; from += LOTTERY_UPDATE_CHUNK)
        {
            int to = Math.min(from + LOTTERY_UPDATE_CHUNK, total);
            enrollmentMapper.batchUpdateLotteryResult(toUpdate.subList(from, to), lotteryUpdateTime);
            // 进度是「已发往数据库」的累计，不是「已提交」：抽签仍是单事务，回调方必须用独立事务写进度
            progress.onProgress(to, total, successCount, failCount);
        }

        // T-3：抽签把部分「已选中」改成了「落选/候补」，占用数必须按报名表全量重算（幂等）。
        // 不再回写 Redis：缓存不是真相，且中签计数与报名行数在并发下可能不同源。
        if (!offeringMap.isEmpty())
        {
            offeringMapper.recountEnrolled(new ArrayList<>(offeringMap.keySet()));
        }

        // 记录种子与抽签时间，并更新轮次状态为已结束
        round.setLotterySeed(effectiveSeed);
        round.setLotteryTime(new Date());
        round.setRoundStatus("2");
        round.setUpdateTime(new Date());
        roundMapper.updateTpmSelectionRound(round);

        result.put("success", true);
        result.put("lotteryCourses", lotteryCount);
        result.put("successCount", successCount);
        result.put("failCount", failCount);
        result.put("seed", effectiveSeed);
        result.put("message", String.format("抽签完成：涉及%d门课程，中签%d人，落选%d人（候补已按序入列，随机种子=%d，可用于结果复现审计）",
                lotteryCount, successCount, failCount, effectiveSeed));
        return result;
    }

    /**
     * F2-2：判断开课是否开启弹性扩容（elastic_enabled='1'）。
     */
    private static boolean isElasticEnabled(TpmCourseOffering offering)
    {
        return offering != null && "1".equals(offering.getElasticEnabled());
    }

    /**
     * F2-2：计算弹性扩容增量。按步长逐步扩容，不超过扩容上限（elastic_max），且不超过实际超出人数（excess）。
     * 缺省：步长 5，上限为原容量上浮 50%（未显式配置 elastic_max 时）。
     *
     * @param offering 开课
     * @param excess   超出原容量的人数
     * @return 可扩容的人数增量（>=0）
     */
    private static int computeElasticAdd(TpmCourseOffering offering, int excess)
    {
        if (excess <= 0) { return 0; }
        int base = offering.getMaxStudents() != null ? offering.getMaxStudents() : 0;
        int step = offering.getElasticStep() != null && offering.getElasticStep() > 0 ? offering.getElasticStep() : 5;
        int ceiling = offering.getElasticMax() != null && offering.getElasticMax() > base
                ? offering.getElasticMax()
                : base + base / 2; // 未配置上限时默认允许上浮 50%
        int room = Math.max(0, ceiling - base);
        int byStep = (excess + step - 1) / step * step; // 按步长向上取整
        return Math.max(0, Math.min(Math.min(byStep, room), excess));
    }

    /**
     * F2-2：志愿优先级权重抽签排序。先按 priority 升序（数值小=志愿优先级高，null 视为最低），
     * 同一优先级子区间内用 seed 派生的确定性随机序列洗牌，保证同志愿公平且结果可复现。
     * 直接对传入列表原地重排。
     */
    private static void orderForWeightedLottery(List<TpmSelectionEnrollment> enrollments, long seed, Long offeringId)
    {
        final long baseSeed = seed + (offeringId == null ? 0L : offeringId);
        enrollments.sort((a, b) -> Integer.compare(priorityKey(a), priorityKey(b)));
        int i = 0;
        java.util.Random rnd = new java.util.Random(baseSeed);
        while (i < enrollments.size())
        {
            int j = i;
            int pi = priorityKey(enrollments.get(i));
            while (j < enrollments.size() && priorityKey(enrollments.get(j)) == pi) { j++; }
            if (j - i > 1)
            {
                Collections.shuffle(enrollments.subList(i, j), new java.util.Random(rnd.nextLong()));
            }
            i = j;
        }
    }

    /** 志愿优先级键：null 视为最低优先级（排最后） */
    private static int priorityKey(TpmSelectionEnrollment e)
    {
        return e.getPriority() == null ? Integer.MAX_VALUE : e.getPriority();
    }
}
