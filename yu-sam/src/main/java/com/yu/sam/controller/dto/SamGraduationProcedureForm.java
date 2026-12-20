package com.yu.sam.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 毕业离校手续表单，只声明客户端可写字段。
 *
 * <p>procedureStatus 与 completeDate 由 toggleItem/autoCheck 依据环节办理明细重算（全部必办环节办结才置
 * 「已完成」并写完成日期），客户端可写即等于可自行宣布离校办结，故剥离；
 * 学号姓名班级与已办/应办环节数为联查展示字段。四个 legacy 清还标志保留：
 * 它们既是旧数据维护入口，也是 LEGACY 型环节自动判定的数据源。</p>
 */
public class SamGraduationProcedureForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 手续ID（编辑时必传） */
    private Long procedureId;

    /** 学生ID */
    @NotNull(message = "学生ID不能为空")
    private Long studentId;

    /** 图书馆清还（0未清 1已清） */
    private String libraryCleared;

    /** 财务结算（0未结 1已结） */
    private String financeCleared;

    /** 宿舍退宿（0未退 1已退） */
    private String dormitoryCleared;

    /** 一卡通退还（0未退 1已退） */
    private String cardReturned;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getProcedureId() { return procedureId; }
    public void setProcedureId(Long procedureId) { this.procedureId = procedureId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getLibraryCleared() { return libraryCleared; }
    public void setLibraryCleared(String libraryCleared) { this.libraryCleared = libraryCleared; }

    public String getFinanceCleared() { return financeCleared; }
    public void setFinanceCleared(String financeCleared) { this.financeCleared = financeCleared; }

    public String getDormitoryCleared() { return dormitoryCleared; }
    public void setDormitoryCleared(String dormitoryCleared) { this.dormitoryCleared = dormitoryCleared; }

    public String getCardReturned() { return cardReturned; }
    public void setCardReturned(String cardReturned) { this.cardReturned = cardReturned; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
