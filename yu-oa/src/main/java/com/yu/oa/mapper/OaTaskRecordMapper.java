package com.yu.oa.mapper;

import java.util.List;
import com.yu.oa.domain.OaTaskRecord;
import com.yu.oa.facade.OaTaskStatVo;

/**
 * 审批任务记录Mapper接口
 * 
 * @author ruoyi
 * @date 2026-07-13
 */
public interface OaTaskRecordMapper 
{
    public OaTaskRecord selectOaTaskRecordByRecordId(Long recordId);
    public List<OaTaskRecord> selectOaTaskRecordByInstanceId(Long instanceId);
    public List<OaTaskRecord> selectOaTaskRecordList(OaTaskRecord oaTaskRecord);
    public int insertOaTaskRecord(OaTaskRecord oaTaskRecord);
    public int updateOaTaskRecord(OaTaskRecord oaTaskRecord);
    public int deleteOaTaskRecordByRecordId(Long recordId);
    public int deleteOaTaskRecordByRecordIds(Long[] recordIds);

    /**
     * 查询指定用户已办理的流程实例ID列表（去重）
     */
    public List<Long> selectDoneInstanceIdsByAssigneeId(Long assigneeId);

    /** F6：聚合审批任务时效原始值（总数/通过/驳回/可计时数/耗时秒） */
    public OaTaskStatVo selectTaskStat();
}
