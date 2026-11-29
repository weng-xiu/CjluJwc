package com.yu.common.office;

import java.util.Date;
import java.util.List;

/**
 * 异步 Office 任务存储契约。
 *
 * <p>实现位于 yu-system；common 只定义契约，业务模块无需反向依赖 system/framework。</p>
 */
public interface OfficeTaskStore
{
    void insert(OfficeTask task);

    /** 查询不含大字节列的任务元数据，供前端轮询。 */
    OfficeTask findMetaById(Long taskId);

    /** 查询完整任务，供执行器读取输入与用户快照。 */
    OfficeTask findById(Long taskId);

    List<OfficeTask> findRecentByOwner(Long ownerUserId, int limit);

    boolean markRunning(Long taskId, Date startTime);

    int updateProgress(Long taskId, int processed, int total);

    int complete(Long taskId, OfficeTaskResult result, Date endTime);

    int fail(Long taskId, String errorMsg, Date endTime);

    List<Long> findPendingBefore(Date createBefore, int limit);

    int failStaleRunning(Date startBefore, String reason, Date endTime);

    int failStalePending(Date createBefore, String reason, Date endTime);

    int deleteExpired(Date expireBefore, int limit);
}
