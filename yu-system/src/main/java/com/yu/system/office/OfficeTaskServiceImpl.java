package com.yu.system.office;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import com.alibaba.fastjson2.JSON;
import com.yu.common.constant.HttpStatus;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskHandlerRegistry;
import com.yu.common.office.OfficeTaskPrincipal;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.office.OfficeTaskStore;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.security.SecurityUtils;

/**
 * 异步 Office 任务服务：提交、归属校验与查询。
 *
 * <p>任务先落库再提交线程池；队列拒绝时明确落失败终态，绝不回落到 HTTP 线程执行。</p>
 */
@Service
public class OfficeTaskServiceImpl implements OfficeTaskService
{
    private static final Logger log = LoggerFactory.getLogger(OfficeTaskServiceImpl.class);

    private static final int MAX_FILE_BYTES = 10 * 1024 * 1024;

    @Autowired
    private OfficeTaskStore officeTaskStore;

    @Autowired
    private OfficeTaskHandlerRegistry officeTaskHandlerRegistry;

    @Autowired
    private OfficeTaskRunner officeTaskRunner;

    @Value("${yu.office-task.retention-days:7}")
    private int retentionDays;

    @Override
    public OfficeTask submit(String taskType, String bizKey, String inputFileName,
            byte[] inputData, Object request)
    {
        if (taskType == null || taskType.isBlank() || taskType.length() > 50)
        {
            throw new ServiceException("异步任务类型不合法");
        }
        if (!officeTaskHandlerRegistry.contains(taskType))
        {
            throw new ServiceException("未注册的异步 Office 任务类型：" + taskType);
        }
        if (bizKey == null || bizKey.isBlank() || bizKey.length() > 100)
        {
            throw new ServiceException("异步任务业务键不合法");
        }
        if (inputFileName != null && inputFileName.length() > 255)
        {
            throw new ServiceException("导入文件名过长");
        }
        if (inputData != null && inputData.length > MAX_FILE_BYTES)
        {
            throw new ServiceException("导入文件不能超过 10MB");
        }

        LoginUser loginUser = SecurityUtils.getLoginUser();
        OfficeTaskPrincipal principal = OfficeTaskPrincipal.capture(loginUser);
        Date now = DateUtils.getNowDate();
        OfficeTask task = new OfficeTask();
        task.setTaskType(taskType);
        task.setBizKey(bizKey);
        task.setOwnerUserId(loginUser.getUserId());
        task.setOwnerUsername(loginUser.getUsername());
        task.setPrincipalJson(JSON.toJSONString(principal));
        task.setRequestJson(request == null ? null : JSON.toJSONString(request));
        task.setInputFileName(inputFileName);
        task.setInputData(inputData);
        task.setTaskStatus(OfficeTask.STATUS_PENDING);
        task.setTotalCount(0);
        task.setProcessedCount(0);
        task.setCreateTime(now);
        task.setExpireTime(new Date(now.getTime() + Math.max(1, retentionDays) * 86400000L));

        try
        {
            officeTaskStore.insert(task);
        }
        catch (DuplicateKeyException e)
        {
            throw new ServiceException("相同业务已有异步任务在执行，请等待完成后再提交");
        }

        try
        {
            officeTaskRunner.executeAsync(task.getTaskId(), taskType);
        }
        catch (Exception e)
        {
            String reason = "异步任务队列已满或线程池拒绝，请稍后重试";
            log.warn("异步任务提交失败：taskId={}, taskType={}, cause={}",
                    task.getTaskId(), taskType, e.getMessage());
            officeTaskStore.fail(task.getTaskId(), reason, DateUtils.getNowDate());
            task.setTaskStatus(OfficeTask.STATUS_FAILED);
            task.setErrorMsg(reason);
            task.setEndTime(DateUtils.getNowDate());
            return task;
        }
        OfficeTask latest = officeTaskStore.findMetaById(task.getTaskId());
        return latest == null ? task : latest;
    }

    @Override
    public OfficeTask getTask(Long taskId)
    {
        return requireAccessible(officeTaskStore.findMetaById(taskId));
    }

    @Override
    public OfficeTask getResult(Long taskId)
    {
        return requireAccessible(officeTaskStore.findById(taskId));
    }

    @Override
    public List<OfficeTask> listRecent(int limit)
    {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        return officeTaskStore.findRecentByOwner(SecurityUtils.getUserId(), safeLimit);
    }

    private OfficeTask requireAccessible(OfficeTask task)
    {
        if (task == null)
        {
            throw new ServiceException("任务不存在或已过期", HttpStatus.NOT_FOUND);
        }
        if (!SecurityUtils.isAdmin() && !Objects.equals(task.getOwnerUserId(), SecurityUtils.getUserId()))
        {
            throw new ServiceException("任务不存在或无权访问", HttpStatus.NOT_FOUND);
        }
        return task;
    }
}
