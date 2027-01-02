package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * 培养方案主子表一次保存表单（T3），只声明客户端可写字段。
 *
 * <p>入参形状与前端 savePlanWithChildren 一致：{@code {plan, courseList, creditList}}。
 * 主体沿用 {@link TpmTrainingPlanForm}（已剔掉 publishStatus/publishDate/version 等状态机字段），
 * 子表沿用 {@link TpmCourseLibraryForm} / {@link TpmCreditStructureForm}，
 * 于是原先「Map 里整块转成领域实体」的通道被收窄成显式白名单：客户端多传的
 * delFlag/planName/createBy/updateBy 等不会再被写进实体。</p>
 *
 * <p>plan 必填且级联校验（方案名称等）；子表不做级联校验——新增方案时子行还不带 planId，
 * 其归属由服务端按主表回填，过早校验会把「新建方案连带课程」这条正常路径挡在 400 上。</p>
 */
public class TpmPlanSaveForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 培养方案主体 */
    @NotNull(message = "培养方案不能为空")
    @Valid
    private TpmTrainingPlanForm plan;

    /** 课程库子表（可为空，为空表示本次不改课程） */
    private List<TpmCourseLibraryForm> courseList;

    /** 学分结构子表（可为空，为空表示本次不改学分结构） */
    private List<TpmCreditStructureForm> creditList;

    public TpmTrainingPlanForm getPlan() { return plan; }
    public void setPlan(TpmTrainingPlanForm plan) { this.plan = plan; }

    public List<TpmCourseLibraryForm> getCourseList() { return courseList; }
    public void setCourseList(List<TpmCourseLibraryForm> courseList) { this.courseList = courseList; }

    public List<TpmCreditStructureForm> getCreditList() { return creditList; }
    public void setCreditList(List<TpmCreditStructureForm> creditList) { this.creditList = creditList; }
}
