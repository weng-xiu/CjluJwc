package com.yu.web.controller.system;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.exception.ServiceException;
import com.yu.common.office.OfficeTask;
import com.yu.common.office.OfficeTaskService;
import com.yu.common.utils.file.FileUtils;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 异步 Office 任务查询与结果下载。
 *
 * <p>不提供任意 taskType 提交入口；任务只能由各业务端点的服务端 Handler 创建。
 * Service 层强制校验任务归属，防止通过顺序 taskId 读取他人导入文件或导出结果。</p>
 */
@RestController
@RequestMapping("/office/task")
@PreAuthorize("isAuthenticated()")
public class OfficeTaskController extends BaseController
{
    @Autowired
    private OfficeTaskService officeTaskService;

    @GetMapping("/recent")
    public AjaxResult recent(@RequestParam(defaultValue = "20") int limit)
    {
        return success(officeTaskService.listRecent(limit));
    }

    @GetMapping("/{taskId}")
    public AjaxResult detail(@PathVariable Long taskId)
    {
        return success(officeTaskService.getTask(taskId));
    }

    @GetMapping("/{taskId}/download")
    public void download(@PathVariable Long taskId, HttpServletResponse response) throws IOException
    {
        OfficeTask task = officeTaskService.getResult(taskId);
        if (!OfficeTask.STATUS_SUCCEEDED.equals(task.getTaskStatus()) || task.getResultData() == null)
        {
            throw new ServiceException("任务结果尚未生成或不是可下载文件");
        }
        String fileName = task.getResultFileName() == null || task.getResultFileName().isBlank()
                ? "office-task-" + taskId : task.getResultFileName();
        response.setContentType(task.getContentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE : task.getContentType());
        response.setContentLength(task.getResultData().length);
        FileUtils.setAttachmentResponseHeader(response, fileName);
        response.getOutputStream().write(task.getResultData());
        response.flushBuffer();
    }
}
