package com.yu.system.office;

import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskResult;
import com.yu.common.office.OfficeTaskStore;
import com.yu.system.mapper.OfficeTaskMapper;

/**
 * 异步 Office 任务 MySQL 存储实现。
 *
 * <p>进度与终态使用 REQUIRES_NEW：业务处理器可能处于长事务中，状态快照必须独立提交，
 * 否则前端轮询永远看不到中间进度，业务回滚后的失败终态也无法可靠落库。</p>
 */
@Repository
public class OfficeTaskStoreImpl implements OfficeTaskStore
{
    private static final int ERROR_MSG_MAX_LENGTH = 1000;

    @Autowired
    private OfficeTaskMapper officeTaskMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void insert(OfficeTask task)
    {
        officeTaskMapper.insert(task);
    }

    @Override
    public OfficeTask findMetaById(Long taskId)
    {
        return officeTaskMapper.findMetaById(taskId);
    }

    @Override
    public OfficeTask findById(Long taskId)
    {
        return officeTaskMapper.findById(taskId);
    }

    @Override
    public List<OfficeTask> findRecentByOwner(Long ownerUserId, int limit)
    {
        return officeTaskMapper.findRecentByOwner(ownerUserId, clamp(limit, 1, 100));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean markRunning(Long taskId, Date startTime)
    {
        return officeTaskMapper.markRunning(taskId, startTime) > 0;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int updateProgress(Long taskId, int processed, int total)
    {
        return officeTaskMapper.updateProgress(taskId, processed, total);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int complete(Long taskId, OfficeTaskResult result, Date endTime)
    {
        return officeTaskMapper.complete(taskId, result, endTime);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int fail(Long taskId, String errorMsg, Date endTime)
    {
        return officeTaskMapper.fail(taskId, truncate(errorMsg), endTime);
    }

    @Override
    public List<Long> findPendingBefore(Date createBefore, int limit)
    {
        return officeTaskMapper.findPendingBefore(createBefore, clamp(limit, 1, 200));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int failStaleRunning(Date startBefore, String reason, Date endTime)
    {
        return officeTaskMapper.failStaleRunning(startBefore, truncate(reason), endTime);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int failStalePending(Date createBefore, String reason, Date endTime)
    {
        return officeTaskMapper.failStalePending(createBefore, truncate(reason), endTime);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public int deleteExpired(Date expireBefore, int limit)
    {
        return officeTaskMapper.deleteExpired(expireBefore, clamp(limit, 1, 1000));
    }

    private int clamp(int value, int min, int max)
    {
        return Math.max(min, Math.min(value, max));
    }

    private String truncate(String text)
    {
        if (text == null)
        {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.length() <= ERROR_MSG_MAX_LENGTH
                ? trimmed : trimmed.substring(0, ERROR_MSG_MAX_LENGTH);
    }
}
