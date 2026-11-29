package com.yu.common.office;

/**
 * 异步 Office 任务处理器。
 *
 * <p>每个 taskType 只能注册一个实现；处理器必须是 Spring Bean，
 * 从而在多实例环境下由任意实例按持久化任务重建执行。</p>
 */
public interface OfficeTaskHandler
{
    String type();

    OfficeTaskResult execute(OfficeTaskContext context) throws Exception;
}
