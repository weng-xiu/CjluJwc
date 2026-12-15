package com.yu.common.enums;

/**
 * 数据源
 * 
 * @author ruoyi
 */
public enum DataSourceType
{
    /**
     * 主库
     */
    MASTER,

    /**
     * 从库
     */
    SLAVE,

    /**
     * 后台批处理库（A-2 运行期隔离：定时任务、导出、AI 等后台线程专用连接池）
     */
    BATCH
}
