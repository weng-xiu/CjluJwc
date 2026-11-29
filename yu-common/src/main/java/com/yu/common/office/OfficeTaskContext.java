package com.yu.common.office;

import com.alibaba.fastjson2.JSON;

/**
 * 处理器执行上下文。
 *
 * <p>请求对象与上传文件在提交时已复制并持久化，处理器不接触 HttpServletResponse、
 * MultipartFile 或请求输入流。</p>
 */
public interface OfficeTaskContext
{
    Long getTaskId();

    String getBizKey();

    String getInputFileName();

    byte[] getInputData();

    String requestJson();

    /** 将服务端提交时固化的参数还原为强类型对象。 */
    default <T> T request(Class<T> type)
    {
        String json = requestJson();
        if (json == null || json.isBlank())
        {
            return null;
        }
        return JSON.parseObject(json, type);
    }

    /** 进度快照由存储实现以独立事务写入。 */
    void updateProgress(int processed, int total);
}
