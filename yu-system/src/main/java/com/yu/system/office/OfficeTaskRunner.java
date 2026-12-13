package com.yu.system.office;

import java.util.Date;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.alibaba.fastjson2.JSON;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskContext;
import com.yu.common.office.OfficeTaskHandler;
import com.yu.common.office.OfficeTaskHandlerRegistry;
import com.yu.common.office.OfficeTaskPrincipal;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.office.OfficeTaskStore;
import com.yu.common.utils.date.DateUtils;

/**
 * 异步 Office 任务执行体与 Quartz 维护入口（bean：officeTaskJob）。
 *
 * <p>执行器只负责状态机与安全上下文恢复，业务规则全部在服务端注册的 Handler 中。
 * 持久化任务使任意应用实例都可接手；条件 UPDATE 保证同一任务不会被并发执行两次。</p>
 */
@Component("officeTaskJob")
public class OfficeTaskRunner
{
    private static final Logger log = LoggerFactory.getLogger(OfficeTaskRunner.class);

    private static final int ERROR_MSG_MAX_LENGTH = 1000;

    @Autowired
    private OfficeTaskStore officeTaskStore;

    @Autowired
    private OfficeTaskHandlerRegistry officeTaskHandlerRegistry;

    @Qualifier("exportTaskExecutor")
    @Autowired
    private Executor exportTaskExecutor;

    @Qualifier("aiTaskExecutor")
    @Autowired
    private Executor aiTaskExecutor;

    @Value("${yu.office-task.requeue-after-seconds:10}")
    private int requeueAfterSeconds;

    @Value("${yu.office-task.pending-timeout-minutes:10}")
    private int pendingTimeoutMinutes;

    @Value("${yu.office-task.running-timeout-minutes:120}")
    private int runningTimeoutMinutes;

    @Value("${yu.office-task.dispatch-batch-size:100}")
    private int dispatchBatchSize;

    @Value("${yu.office-task.cleanup-batch-size:200}")
    private int cleanupBatchSize;

    /** 提交到有界线程池；队满由拒绝策略明确抛出，不进行同步回退。 */
    public void executeAsync(Long taskId)
    {
        OfficeTask task = officeTaskStore.findById(taskId);
        executeAsync(taskId, task == null ? null : task.getTaskType());
    }

    /** 正常提交已携带任务类型；Quartz 重派先读取持久化任务再进入同一路由。 */
    public void executeAsync(Long taskId, String taskType)
    {
        executorFor(taskType).execute(() -> execute(taskId));
    }

    private Executor executorFor(String taskType)
    {
        if (taskType == null || taskType.isBlank())
        {
            return exportTaskExecutor;
        }
        String executor = officeTaskHandlerRegistry.executor(taskType);
        if (OfficeTaskHandler.EXECUTOR_AI.equals(executor))
        {
            return aiTaskExecutor;
        }
        if (OfficeTaskHandler.EXECUTOR_EXPORT.equals(executor))
        {
            return exportTaskExecutor;
        }
        throw new IllegalStateException("异步任务执行池不合法：" + executor);
    }

    /** 执行一个已落库任务；线程池 worker、恢复调度与单测共用此入口。 */
    public void execute(Long taskId)
    {
        OfficeTask task = officeTaskStore.findById(taskId);
        if (task == null)
        {
            log.warn("异步 Office 任务不存在或已清理：taskId={}", taskId);
            return;
        }
        Date startTime = DateUtils.getNowDate();
        if (!officeTaskStore.markRunning(taskId, startTime))
        {
            log.info("异步 Office 任务已被其他执行者接手或已结束，跳过：taskId={}", taskId);
            return;
        }

        SecurityContext previous = SecurityContextHolder.getContext();
        try
        {
            OfficeTaskPrincipal principal = JSON.parseObject(task.getPrincipalJson(), OfficeTaskPrincipal.class);
            if (principal == null || principal.getUserId() == null)
            {
                throw new IllegalArgumentException("异步任务身份快照缺失");
            }
            LoginUser loginUser = principal.toLoginUser();
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(new UsernamePasswordAuthenticationToken(
                    loginUser, null, loginUser.getAuthorities()));
            SecurityContextHolder.setContext(context);

            OfficeTaskContext taskContext = new DefaultOfficeTaskContext(task, officeTaskStore);
            OfficeTaskHandler handler = officeTaskHandlerRegistry.require(task.getTaskType());
            OfficeTaskResult result = handler.execute(taskContext);
            if (result == null)
            {
                throw new IllegalStateException("异步任务处理器未返回结果");
            }
            int rows = officeTaskStore.complete(taskId, result, DateUtils.getNowDate());
            if (rows == 0)
            {
                log.warn("异步 Office 任务成功结果写回失败（任务已不是执行中）：taskId={}", taskId);
            }
        }
        catch (Exception e)
        {
            log.error("异步 Office 任务执行失败：taskId={}, taskType={}", taskId, task.getTaskType(), e);
            try
            {
                officeTaskStore.fail(taskId, describe(e), DateUtils.getNowDate());
            }
            catch (Exception writeFailure)
            {
                log.error("异步 Office 任务失败终态写入失败：taskId={}", taskId, writeFailure);
            }
        }
        finally
        {
            SecurityContextHolder.setContext(previous);
        }
    }

    /** Quartz 每分钟调用：超时收敛 → 重派遗留任务 → 清理过期终态。 */
    public void maintain()
    {
        recoverStale();
        dispatchPending();
        cleanupExpired();
    }

    /** 重派提交后因进程退出等原因遗留在待执行状态的任务。 */
    public void dispatchPending()
    {
        Date cutoff = new Date(System.currentTimeMillis() - Math.max(1, requeueAfterSeconds) * 1000L);
        List<Long> taskIds = officeTaskStore.findPendingBefore(cutoff, Math.max(1, dispatchBatchSize));
        for (Long taskId : taskIds)
        {
            try
            {
                executeAsync(taskId);
            }
            catch (RejectedExecutionException e)
            {
                // 持久化待执行队列继续保留，下一轮 Quartz 再试；不把暂时队满误判为业务失败。
                log.warn("异步 Office 任务重派被线程池拒绝，保留待执行：taskId={}", taskId);
                break;
            }
            catch (Exception e)
            {
                log.error("异步 Office 任务重派异常：taskId={}", taskId, e);
            }
        }
    }

    /** 收敛长时间无人接手的待执行任务与实例崩溃后遗留的执行中任务。 */
    public void recoverStale()
    {
        Date now = DateUtils.getNowDate();
        Date pendingBefore = new Date(now.getTime() - Math.max(1, pendingTimeoutMinutes) * 60000L);
        Date runningBefore = new Date(now.getTime() - Math.max(1, runningTimeoutMinutes) * 60000L);
        int pending = officeTaskStore.failStalePending(pendingBefore,
                "任务长时间未执行，已由维护任务收敛为失败，请重新提交", now);
        int running = officeTaskStore.failStaleRunning(runningBefore,
                "任务执行超时或执行实例已退出，请重新提交", now);
        if (pending > 0 || running > 0)
        {
            log.warn("异步 Office 任务超时收敛：pending={}, running={}", pending, running);
        }
    }

    /** 分批清理过期终态，避免一次性删除大结果集。 */
    public void cleanupExpired()
    {
        int batchSize = Math.max(1, cleanupBatchSize);
        for (int round = 0; round < 10; round++)
        {
            int deleted = officeTaskStore.deleteExpired(DateUtils.getNowDate(), batchSize);
            if (deleted < batchSize)
            {
                return;
            }
        }
    }

    private String describe(Exception e)
    {
        String message = e.getMessage();
        String text = message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
        return text.length() <= ERROR_MSG_MAX_LENGTH ? text : text.substring(0, ERROR_MSG_MAX_LENGTH);
    }

    /** 默认上下文把进度回调转交独立事务的 Store。 */
    private static class DefaultOfficeTaskContext implements OfficeTaskContext
    {
        private final OfficeTask task;

        private final OfficeTaskStore store;

        DefaultOfficeTaskContext(OfficeTask task, OfficeTaskStore store)
        {
            this.task = task;
            this.store = store;
        }

        @Override
        public Long getTaskId()
        {
            return task.getTaskId();
        }

        @Override
        public String getBizKey()
        {
            return task.getBizKey();
        }

        @Override
        public String getInputFileName()
        {
            return task.getInputFileName();
        }

        @Override
        public byte[] getInputData()
        {
            return task.getInputData();
        }

        @Override
        public String requestJson()
        {
            return task.getRequestJson();
        }

        @Override
        public void updateProgress(int processed, int total)
        {
            if (processed < 0 || total < 0 || processed > total)
            {
                throw new IllegalArgumentException("异步任务进度不合法");
            }
            store.updateProgress(task.getTaskId(), processed, total);
        }
    }
}
