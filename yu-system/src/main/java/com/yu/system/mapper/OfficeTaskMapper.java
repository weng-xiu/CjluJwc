package com.yu.system.mapper;

import java.util.Date;
import java.util.List;

import org.apache.ibatis.annotations.Param;

import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskResult;

/**
 * 异步 Office 任务 Mapper。
 *
 * <p>所有状态迁移均带旧状态谓词，禁止 read-then-write；active_key 是生成列，任何 DML 不得写入。</p>
 */
public interface OfficeTaskMapper
{
    int insert(OfficeTask task);

    OfficeTask findMetaById(@Param("taskId") Long taskId);

    OfficeTask findById(@Param("taskId") Long taskId);

    List<OfficeTask> findRecentByOwner(@Param("ownerUserId") Long ownerUserId, @Param("limit") int limit);

    int markRunning(@Param("taskId") Long taskId, @Param("startTime") Date startTime);

    int updateProgress(@Param("taskId") Long taskId, @Param("processed") int processed,
            @Param("total") int total);

    int complete(@Param("taskId") Long taskId, @Param("result") OfficeTaskResult result,
            @Param("endTime") Date endTime);

    int fail(@Param("taskId") Long taskId, @Param("errorMsg") String errorMsg,
            @Param("endTime") Date endTime);

    List<Long> findPendingBefore(@Param("createBefore") Date createBefore, @Param("limit") int limit);

    int failStaleRunning(@Param("startBefore") Date startBefore, @Param("reason") String reason,
            @Param("endTime") Date endTime);

    int failStalePending(@Param("createBefore") Date createBefore, @Param("reason") String reason,
            @Param("endTime") Date endTime);

    int deleteExpired(@Param("expireBefore") Date expireBefore, @Param("limit") int limit);
}
