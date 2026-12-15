package com.yu.sam.facade;

import java.util.Map;

import com.yu.sam.domain.SamStudent;

/**
 * 学籍学位域协作门面（A-2）。
 *
 * <p>定时任务与教务模块只通过本门面使用学业预警与学生查询能力，不再直接依赖
 * {@code com.yu.sam.service.impl} 下的具体实现。</p>
 *
 * @author cjlu
 */
public interface SamCollaborationFacade
{
    /**
     * 批量生成学业预警。
     *
     * @param semesterId 学期 ID
     * @return 生成统计
     */
    Map<String, Object> generateWarningsBatch(Long semesterId);

    /**
     * 按学生 ID 查询学籍学生。
     *
     * @param studentId 学生 ID
     * @return 学籍学生
     */
    SamStudent selectSamStudentByStudentId(Long studentId);
}
