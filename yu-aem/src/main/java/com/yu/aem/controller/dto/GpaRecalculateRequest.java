package com.yu.aem.controller.dto;

import java.io.Serializable;
import jakarta.validation.constraints.Size;

/**
 * GPA 批量重算请求，只声明客户端可写字段。
 *
 * <p>两个参数都可为空：不传学期则按算法全量重算、不传算法则用内置默认算法，
 * 服务端 {@code batchRecalculateGpa(semesterId, algorithmCode)} 已按 null 语义处理，
 * 因此这里不加必填，避免把「全量重算」这条正常用法挡在 400 上。</p>
 */
public class GpaRecalculateRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 学期ID（可选：为空表示不限学期） */
    private Long semesterId;

    /** 算法编码（可选：为空表示使用默认算法） */
    @Size(max = 50, message = "算法编码长度不能超过50个字符")
    private String algorithmCode;

    public Long getSemesterId() { return semesterId; }
    public void setSemesterId(Long semesterId) { this.semesterId = semesterId; }

    public String getAlgorithmCode() { return algorithmCode; }
    public void setAlgorithmCode(String algorithmCode) { this.algorithmCode = algorithmCode; }
}
