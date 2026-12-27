package com.yu.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.yu.common.core.domain.entity.SysOperLog;

/**
 * 操作日志 数据层
 * 
 * @author ruoyi
 */
public interface SysOperLogMapper
{
    /**
     * 新增操作日志
     * 
     * @param operLog 操作日志对象
     */
    public void insertOperlog(SysOperLog operLog);

    /**
     * 查询系统操作日志集合
     * 
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    public List<SysOperLog> selectOperLogList(SysOperLog operLog);

    /**
     * 批量删除系统操作日志
     * 
     * @param operIds 需要删除的操作日志ID
     * @return 结果
     */
    public int deleteOperLogByIds(Long[] operIds);

    /**
     * 查询操作日志详细
     * 
     * @param operId 操作ID
     * @return 操作日志对象
     */
    public SysOperLog selectOperLogById(Long operId);

    /**
     * 清空操作日志
     */
    public void cleanOperLog();

    /** 按操作时间分批删除超过保留期的日志。 */
    int deleteExpired(@Param("operBefore") Date operBefore, @Param("limit") int limit);

    /** S-9：查询 sys_oper_log 分区名与上界描述（未分区表返回空列表） */
    List<Map<String, Object>> selectPartitions();

    /** S-9：删除指定分区（分区名须先经 SqlUtil.assertIdentifierIn 白名单校验） */
    int dropPartition(@Param("partitionName") String partitionName);

    /** S-9：将 p_max 重组为「当月分区 + p_max」，自动补建当月分区 */
    int reorganizeMaxPartition(@Param("partitionName") String partitionName, @Param("upperBound") String upperBound);
}
