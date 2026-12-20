package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 成绩权重配置表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值；
 * courseName 是列表联查 tpm_course_library 带出的展示字段、不映射 aem_grade_weight 列，
 * 回传也落不了库，故不声明。以上字段刻意不出现在本表单。
 * 占比之和须为 100 的规则由 AemGradeWeightServiceImpl.checkWeight 判定（跨字段，不在字段注解里重复）。</p>
 */
public class AemGradeWeightForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 权重配置ID（编辑时必传） */
    private Long weightId;

    /** 课程ID（精确匹配，为空表示非课程级） */
    private Long courseId;

    /** 课程类别（为空表示非类别级） */
    private String courseCategory;

    /** 平时成绩占比（百分数，如30表示30%） */
    @NotNull(message = "平时占比不能为空")
    private Double regularRatio;

    /** 考试成绩占比（百分数，如70表示70%） */
    @NotNull(message = "考试占比不能为空")
    private Double examRatio;

    /** 状态（0启用 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getWeightId() { return weightId; }
    public void setWeightId(Long weightId) { this.weightId = weightId; }

    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }

    public String getCourseCategory() { return courseCategory; }
    public void setCourseCategory(String courseCategory) { this.courseCategory = courseCategory; }

    public Double getRegularRatio() { return regularRatio; }
    public void setRegularRatio(Double regularRatio) { this.regularRatio = regularRatio; }

    public Double getExamRatio() { return examRatio; }
    public void setExamRatio(Double examRatio) { this.examRatio = examRatio; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
