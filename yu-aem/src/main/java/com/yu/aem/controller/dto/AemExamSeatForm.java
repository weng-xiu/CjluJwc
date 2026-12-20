package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.NotNull;

/**
 * 考场座位编排表单，只声明客户端可写字段。
 *
 * <p>审计列（createBy/createTime/updateBy/updateTime）由 BaseEntity 与服务端赋值；
 * 本表不含流程/审批类字段 —— insertAemExamSeat/updateAemExamSeat 只补时间戳，
 * 座位状态（0正常 1缺考）是业务列而非服务端改写量（自动排座/导入各自直接 set），
 * 故保留 status 供缺考登记使用。以上被剥离字段刻意不出现在本表单，
 * 故不会被请求体绑定进实体。</p>
 */
public class AemExamSeatForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 座位ID（编辑时必传） */
    private Long seatId;

    /** 考试ID */
    @NotNull(message = "考试ID不能为空")
    private Long examId;

    /** 教室ID */
    @NotNull(message = "教室ID不能为空")
    private Long classroomId;

    /** 学生ID */
    private Long studentId;

    /** 座位号 */
    private Integer seatNumber;

    /** 行号 */
    private Integer rowNumber;

    /** 列号 */
    private Integer colNumber;

    /** 状态（0正常 1缺考） */
    private String status;

    /** 备注 */
    private String remark;

    public Long getSeatId() { return seatId; }
    public void setSeatId(Long seatId) { this.seatId = seatId; }

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }

    public Long getClassroomId() { return classroomId; }
    public void setClassroomId(Long classroomId) { this.classroomId = classroomId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Integer getSeatNumber() { return seatNumber; }
    public void setSeatNumber(Integer seatNumber) { this.seatNumber = seatNumber; }

    public Integer getRowNumber() { return rowNumber; }
    public void setRowNumber(Integer rowNumber) { this.rowNumber = rowNumber; }

    public Integer getColNumber() { return colNumber; }
    public void setColNumber(Integer colNumber) { this.colNumber = colNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
