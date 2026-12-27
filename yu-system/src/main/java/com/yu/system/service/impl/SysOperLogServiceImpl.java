package com.yu.system.service.impl;

import com.yu.common.spi.log.OperLogSink;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.common.core.domain.entity.SysOperLog;
import com.yu.common.exception.UtilException;
import com.yu.common.utils.sql.SqlUtil;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.mapper.SysOperLogMapper;

/**
 * 操作日志 服务层处理
 * 
 * @author ruoyi
 */
@Service
public class SysOperLogServiceImpl implements OperLogSink
{
    @Autowired
    private SysOperLogMapper operLogMapper;

    /**
     * 新增操作日志
     * 
     * @param operLog 操作日志对象
     */
    public void insertOperlog(SysOperLog operLog)
    {
        operLogMapper.insertOperlog(operLog);
    }

    /**
     * 查询系统操作日志集合
     * 
     * @param operLog 操作日志对象
     * @return 操作日志集合
     */
    public List<SysOperLog> selectOperLogList(SysOperLog operLog)
    {
        return operLogMapper.selectOperLogList(operLog);
    }

    /**
     * 批量删除系统操作日志
     * 
     * @param operIds 需要删除的操作日志ID
     * @return 结果
     */
    public int deleteOperLogByIds(Long[] operIds)
    {
        return operLogMapper.deleteOperLogByIds(operIds);
    }

    /**
     * 查询操作日志详细
     * 
     * @param operId 操作ID
     * @return 操作日志对象
     */
    public SysOperLog selectOperLogById(Long operId)
    {
        return operLogMapper.selectOperLogById(operId);
    }

    /**
     * 清空操作日志
     */
    public void cleanOperLog()
    {
        operLogMapper.cleanOperLog();
    }

    public int deleteExpired(Date operBefore, int limit)
    {
        return operLogMapper.deleteExpired(operBefore, limit);
    }

    /** S-9：查询操作日志表分区清单（未分区表返回空列表）。 */
    public List<Map<String, Object>> selectPartitions()
    {
        return operLogMapper.selectPartitions();
    }

    /**
     * S-9：删除已过保留期的分区；分区名必须落在本次查出的分区名集合内，防动态 SQL 注入。
     */
    public int dropPartition(String partitionName, List<String> allowedPartitionNames)
    {
        if (StringUtils.isEmpty(partitionName))
        {
            return 0;
        }
        SqlUtil.assertIdentifierIn(partitionName, allowedPartitionNames, "操作日志分区名");
        return operLogMapper.dropPartition(partitionName);
    }

    /**
     * S-9：在 p_max 之前自动补建当月分区，避免新月写入全部落入 p_max 失去分区收益。
     *
     * @param partitionName          目标分区名（pYYYYMM）
     * @param upperBound             分区上界日期（yyyy-MM-dd，通常为下月 1 日）
     * @param existingPartitionNames 当前已有分区名集合（已存在则跳过）
     * @return 影响行数（已存在或无需补建时返回 0）
     */
    public int reorganizeMaxPartition(String partitionName, String upperBound, List<String> existingPartitionNames)
    {
        SqlUtil.assertIdentifier(partitionName, "操作日志分区名");
        if (StringUtils.isEmpty(partitionName) || !partitionName.matches("p\\d{6}"))
        {
            throw new UtilException("操作日志分区名必须为 pYYYYMM 格式：" + partitionName);
        }
        if (existingPartitionNames != null)
        {
            for (String existing : existingPartitionNames)
            {
                if (partitionName.equalsIgnoreCase(existing))
                {
                    return 0;
                }
            }
        }
        if (StringUtils.isEmpty(upperBound) || !upperBound.matches("\\d{4}-\\d{2}-\\d{2}"))
        {
            throw new UtilException("操作日志分区上界必须为 yyyy-MM-dd：" + upperBound);
        }
        LocalDate.parse(upperBound);
        return operLogMapper.reorganizeMaxPartition(partitionName, upperBound);
    }
}
