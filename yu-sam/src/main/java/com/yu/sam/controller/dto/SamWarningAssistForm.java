package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 预警帮扶任务派发表单，只声明客户端可写字段。
 *
 * <p>派发是状态机起点：assistStatus 由 dispatch 兜底为「待认领」，followCount 兜底为 0，
 * 随后的 claim/follow/finish 才会改写认领时间、跟踪次数、最近跟踪时间、完成时间与完结说明。
 * 这些字段客户端可写即等于可自行把任务标成「已完成」并伪造跟踪次数，故一律剥离
 * （finishRemark 另有 finish/close 专用动作承载）。
 * 学生姓名/学号保留：派发对话框支持手工补录冗余展示信息，insert 会落库。</p>
 */
public class SamWarningAssistForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 关联预警ID */
    @NotNull(message = "预警ID不能为空")
    private Long warningId;

    /** 学生ID */
    private Long studentId;

    /** 学期ID */
    private Long semesterId;

    /** 学生姓名（冗余展示） */
    private String studentName;

    /** 学号（冗余展示） */
    private String studentNo;

    /** 预警类型（0成绩 1学分 2出勤 3综合） */
    private String warningType;

    /** 预警级别（0一般 1严重 2高危） */
    private String warningLevel;

    /** 帮扶人用户ID */
    private Long helperUserId;

    /** 帮扶人姓名 */
    private String helperName;

    /** 首次帮扶措施 */
    private String measure;

    /** 备注 */
    private String remark;

    public Long getWarningId() { return warningId; }
    public void setWarningId(Long warningId) { this.warningId = warningId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getStudentNo() { return studentNo; }
    public void setStudentNo(String studentNo) { this.studentNo = studentNo; }

    public String getWarningType() { return warningType; }
    public void setWarningType(String warningType) { this.warningType = warningType; }

    public String getWarningLevel() { return warningLevel; }
    public void setWarningLevel(String warningLevel) { this.warningLevel = warningLevel; }

    public Long getHelperUserId() { return helperUserId; }
    public void setHelperUserId(Long helperUserId) { this.helperUserId = helperUserId; }

    public String getHelperName() { return helperName; }
    public void setHelperName(String helperName) { this.helperName = helperName; }

    public String getMeasure() { return measure; }
    public void setMeasure(String measure) { this.measure = measure; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
