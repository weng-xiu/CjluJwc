package com.yu.common.office;

/**
 * 异步 Office 任务处理器。
 *
 * <p>每个 taskType 只能注册一个实现；处理器必须是 Spring Bean，
 * 从而在多实例环境下由任意实例按持久化任务重建执行。</p>
 */
public interface OfficeTaskHandler
{
    /** 默认使用通用导出池，已有导入导出处理器无需改动。 */
    String EXECUTOR_EXPORT = "export";

    /** AI 等阻塞网络 IO 任务使用独立线程池。 */
    String EXECUTOR_AI = "ai";

    String type();

    /** 正常提交与 Quartz 重派共用同一执行池路由。 */
    default String executor()
    {
        return EXECUTOR_EXPORT;
    }

    OfficeTaskResult execute(OfficeTaskContext context) throws Exception;
}
