package com.yu.aem.controller.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import jakarta.validation.constraints.Size;

/**
 * GPA 分数段映射表单，只声明客户端可写字段。
 *
 * <p>保存映射端 {@code POST /aem/gpaConfig/mappings/{configId}} 的请求体是<b>数组</b>（前端直接提交
 * 映射行列表），故此处不做整体包装、也不改变报文形状。服务端确定的两列因此不进表单：
 * configId 取路径变量、mappingId 由库自增；实体上的其余字段客户端一概不可写。</p>
 *
 * <p>元素级约束受「数组形参不参与级联校验」限制不会自动生效，这里保留注解是为了与实体口径一致，
 * 并作为后续改为包装对象时的现成约束。</p>
 */
public class GpaScoreMappingForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 分数下限 */
    private BigDecimal minScore;

    /** 分数上限 */
    private BigDecimal maxScore;

    /** 绩点 */
    private BigDecimal gradePoint;

    /** 等级（对应库表 grade_level varchar(20)） */
    @Size(max = 20, message = "等级长度不能超过20个字符")
    private String gradeLevel;

    /** 排序（为空时服务端按数组下标回填） */
    private Integer sortOrder;

    public BigDecimal getMinScore() { return minScore; }
    public void setMinScore(BigDecimal minScore) { this.minScore = minScore; }

    public BigDecimal getMaxScore() { return maxScore; }
    public void setMaxScore(BigDecimal maxScore) { this.maxScore = maxScore; }

    public BigDecimal getGradePoint() { return gradePoint; }
    public void setGradePoint(BigDecimal gradePoint) { this.gradePoint = gradePoint; }

    public String getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
