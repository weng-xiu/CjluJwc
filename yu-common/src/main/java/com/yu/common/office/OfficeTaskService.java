package com.yu.common.office;

import java.util.List;

/**
 * 异步 Office 任务服务契约。
 *
 * <p>实现位于 yu-system，业务模块通过该契约提交任务，无需依赖系统模块实现。</p>
 */
public interface OfficeTaskService
{
    /** 提交任务；taskType 必须是服务端已注册的处理器类型。 */
    OfficeTask submit(String taskType, String bizKey, String inputFileName,
            byte[] inputData, Object request);

    /** 查询本人任务元数据；管理员可查询任意任务。 */
    OfficeTask getTask(Long taskId);

    /** 查询本人完整任务，供结果文件下载使用。 */
    OfficeTask getResult(Long taskId);

    /** 查询当前用户最近提交的任务。 */
    List<OfficeTask> listRecent(int limit);
}
