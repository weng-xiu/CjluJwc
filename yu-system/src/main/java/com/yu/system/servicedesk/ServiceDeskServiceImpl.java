package com.yu.system.servicedesk;

import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import com.yu.common.exception.ServiceException;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysServiceRating;
import com.yu.system.domain.SysTodo;
import com.yu.system.domain.SysTodoCompletedStat;
import com.yu.system.mapper.SysServiceRatingMapper;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.service.impl.SysTodoServiceImpl;

/**
 * 一站式服务大厅实现（N3）。
 *
 * <p>时效看板与超时催办均为对统一待办 {@code sys_todo} 的只读聚合，无需新增表；
 * 催办提醒复用 A2 的事件通道下发，天然具备故障隔离能力。
 *
 * @author N3
 */
@Service
public class ServiceDeskServiceImpl
{
    /** 待办状态：0 待办 */
    private static final String STATUS_PENDING = "0";

    /** 消息类型：1 通知 */
    private static final String MSG_TYPE_NOTICE = "1";

    /** 一小时毫秒数 */
    private static final long HOUR_MILLIS = 3600_000L;

    /** 评价内容最大长度 */
    private static final int RATING_CONTENT_MAX_LENGTH = 500;

    @Autowired
    private SysTodoServiceImpl sysTodoService;

    @Autowired
    private SysServiceRatingMapper serviceRatingMapper;

    @Autowired
    private ServiceItemCatalog catalog;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public Collection<ServiceItemDef> catalog()
    {
        return catalog.list();
    }

    public ServiceDashboardVo dashboard()
    {
        return computeDashboard(loadPending(), loadCompletedStats(), System.currentTimeMillis());
    }

    /**
     * F6：门户待办办结后提交好差评。
     *
     * <p>仅允许待办接收人评价本人已办结的待办，且同一待办只能评价一次；
     * 评分范围 1~5，评价内容最长 500 字。</p>
     *
     * @param todoId   待办 ID
     * @param score    评分（1~5）
     * @param content  评价内容（可空）
     * @param raterId  评价人用户 ID
     * @param raterName 评价人用户名
     * @return 影响行数
     */
    public int submitRating(Long todoId, Integer score, String content, Long raterId, String raterName)
    {
        if (todoId == null || raterId == null)
        {
            throw new ServiceException("待办与评价人不能为空");
        }
        if (score == null || score < 1 || score > 5)
        {
            throw new ServiceException("评分必须在 1~5 之间");
        }
        SysTodo todo = sysTodoService.selectTodoById(todoId);
        if (todo == null)
        {
            throw new ServiceException("待办不存在或已被删除");
        }
        if (!"1".equals(todo.getStatus()))
        {
            throw new ServiceException("待办尚未办结，暂不可评价");
        }
        if (!raterId.equals(todo.getReceiverId()))
        {
            throw new ServiceException("仅待办接收人可评价该事项");
        }
        if (serviceRatingMapper.selectByTodoAndRater(todoId, raterId) != null)
        {
            throw new ServiceException("该待办已评价，请勿重复提交");
        }
        String trimmedContent = content == null ? null : content.trim();
        if (trimmedContent != null && trimmedContent.length() > RATING_CONTENT_MAX_LENGTH)
        {
            throw new ServiceException("评价内容不能超过 " + RATING_CONTENT_MAX_LENGTH + " 字");
        }
        SysServiceRating rating = new SysServiceRating();
        rating.setTodoId(todoId);
        rating.setBusinessType(todo.getBusinessType());
        rating.setBusinessId(todo.getBusinessId());
        rating.setReceiverId(todo.getReceiverId());
        rating.setRaterId(raterId);
        rating.setScore(score);
        rating.setContent(trimmedContent);
        rating.setCreateBy(raterName);
        rating.setCreateTime(new Date());
        return serviceRatingMapper.insertRating(rating);
    }

    /**
     * F6：好差评统计（总评价数 / 平均分 / 好评数 / 好评率）。
     */
    public ServiceRatingStatVo ratingStat()
    {
        ServiceRatingStatVo stat = serviceRatingMapper.selectStat();
        if (stat == null)
        {
            stat = new ServiceRatingStatVo();
        }
        int total = stat.getTotal();
        stat.setAvgScore(total > 0 ? round2((double) stat.getTotalScore() / total) : 0D);
        stat.setGoodRate(total > 0 ? round2(stat.getGoodCount() * 100.0D / total) : 0D);
        return stat;
    }

    /** 加载已办时效聚合；无数据时返回空列表 */
    private List<SysTodoCompletedStat> loadCompletedStats()
    {
        List<SysTodoCompletedStat> stats = sysTodoService.selectCompletedStats();
        return stats == null ? Collections.emptyList() : stats;
    }

    public int urgeOverdue()
    {
        long now = System.currentTimeMillis();
        int urged = 0;
        for (SysTodo todo : loadPending())
        {
            ServiceItemDef def = catalog.resolve(todo.getBusinessType());
            long elapsedHours = elapsedHours(todo, now);
            if (def.levelOf(elapsedHours) == ServiceItemDef.AgingLevel.OVERDUE)
            {
                eventPublisher.publishEvent(new MessagePushedEvent(buildUrgeMessage(todo, def, elapsedHours)));
                urged++;
            }
        }
        return urged;
    }

    /** 加载全校待办（status=0） */
    private List<SysTodo> loadPending()
    {
        SysTodo query = new SysTodo();
        query.setStatus(STATUS_PENDING);
        return sysTodoService.selectTodoList(query);
    }

    /**
     * 计算时效看板（包内可见，便于以固定 now 做单元测试）。
     *
     * @param pending    待办列表
     * @param nowMillis  当前时间基准（毫秒）
     */
    ServiceDashboardVo computeDashboard(List<SysTodo> pending, long nowMillis)
    {
        return computeDashboard(pending, Collections.emptyList(), nowMillis);
    }

    /**
     * F6：在在办时效分档基础上合并已办数量与平均办理时长。
     *
     * @param pending        在办待办列表
     * @param completedStats 已办时效聚合（可为空）
     * @param nowMillis      当前时间基准（毫秒）
     */
    ServiceDashboardVo computeDashboard(List<SysTodo> pending, List<SysTodoCompletedStat> completedStats,
            long nowMillis)
    {
        ServiceDashboardVo vo = new ServiceDashboardVo();
        vo.setGeneratedAt(new Date(nowMillis));
        Map<String, ServiceDashboardVo.ItemStat> statMap = new LinkedHashMap<>();
        int normal = 0;
        int nearDue = 0;
        int overdue = 0;

        if (pending != null)
        {
            for (SysTodo todo : pending)
            {
                ServiceItemDef def = catalog.resolve(todo.getBusinessType());
                long elapsedHours = elapsedHours(todo, nowMillis);
                ServiceItemDef.AgingLevel level = def.levelOf(elapsedHours);

                ServiceDashboardVo.ItemStat stat = itemStat(statMap, def);
                stat.setTotal(stat.getTotal() + 1);
                stat.setOldestHours(Math.max(stat.getOldestHours(), elapsedHours));
                switch (level)
                {
                    case OVERDUE:
                        stat.setOverdue(stat.getOverdue() + 1);
                        overdue++;
                        break;
                    case NEAR_DUE:
                        stat.setNearDue(stat.getNearDue() + 1);
                        nearDue++;
                        break;
                    default:
                        stat.setNormal(stat.getNormal() + 1);
                        normal++;
                        break;
                }
            }
        }

        int completedTotal = 0;
        int completedTimed = 0;
        long completedSeconds = 0L;
        Map<String, Integer> itemTimed = new LinkedHashMap<>();
        Map<String, Long> itemSeconds = new LinkedHashMap<>();
        if (completedStats != null)
        {
            for (SysTodoCompletedStat stat : completedStats)
            {
                ServiceItemDef def = catalog.resolve(stat.getBusinessType());
                ServiceDashboardVo.ItemStat item = itemStat(statMap, def);
                item.setCompletedCount(item.getCompletedCount() + stat.getCompletedCount());
                itemTimed.merge(def.code(), stat.getTimedCount(), Integer::sum);
                itemSeconds.merge(def.code(), stat.getTotalSeconds(), Long::sum);
                completedTotal += stat.getCompletedCount();
                completedTimed += stat.getTimedCount();
                completedSeconds += stat.getTotalSeconds();
            }
        }
        for (Map.Entry<String, ServiceDashboardVo.ItemStat> entry : statMap.entrySet())
        {
            int timed = itemTimed.getOrDefault(entry.getKey(), 0);
            long seconds = itemSeconds.getOrDefault(entry.getKey(), 0L);
            entry.getValue().setAvgHandleHours(timed > 0 ? round2((double) seconds / 3600.0D / timed) : 0D);
        }

        vo.setTotalPending(pending == null ? 0 : pending.size());
        vo.setNormalCount(normal);
        vo.setNearDueCount(nearDue);
        vo.setOverdueCount(overdue);
        vo.setCompletedCount(completedTotal);
        vo.setAvgHandleHours(completedTimed > 0 ? round2((double) completedSeconds / 3600.0D / completedTimed) : 0D);
        vo.setItems(new java.util.ArrayList<>(statMap.values()));
        return vo;
    }

    /** 取或建事项统计项 */
    private ServiceDashboardVo.ItemStat itemStat(Map<String, ServiceDashboardVo.ItemStat> statMap, ServiceItemDef def)
    {
        ServiceDashboardVo.ItemStat stat = statMap.get(def.code());
        if (stat == null)
        {
            stat = new ServiceDashboardVo.ItemStat();
            stat.setCode(def.code());
            stat.setName(def.name());
            stat.setCategory(def.category());
            stat.setSlaHours(def.slaHours());
            statMap.put(def.code(), stat);
        }
        return stat;
    }

    /** 保留 2 位小数 */
    private static double round2(double value)
    {
        return Math.round(value * 100.0D) / 100.0D;
    }

    /** 计算待办已挂起小时数，无创建时间的按 0 处理 */
    private long elapsedHours(SysTodo todo, long nowMillis)
    {
        Date createTime = todo.getCreateTime();
        if (createTime == null)
        {
            return 0L;
        }
        long delta = nowMillis - createTime.getTime();
        return delta <= 0 ? 0L : delta / HOUR_MILLIS;
    }

    /** 构造催办提醒消息 */
    private SysMessage buildUrgeMessage(SysTodo todo, ServiceItemDef def, long elapsedHours)
    {
        SysMessage msg = new SysMessage();
        msg.setReceiverId(todo.getReceiverId());
        msg.setMsgType(MSG_TYPE_NOTICE);
        msg.setTitle("【超时催办】" + def.name() + "：" + todo.getTitle());
        msg.setContent("该事项已挂起 " + elapsedHours + " 小时，超过时效基线 " + def.slaHours() + " 小时，请尽快办理。");
        msg.setBusinessType("serviceDeskUrge");
        msg.setBusinessId(todo.getTodoId());
        msg.setCreateBy("system");
        return msg;
    }
}
