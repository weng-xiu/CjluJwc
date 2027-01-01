package com.yu.tpm.controller.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 教材目录表单，只声明客户端可写字段。
 */
public class TpmTextbookForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 教材ID（编辑时必传） */
    private Long textbookId;

    /** 教材编码 */
    @NotBlank(message = "教材编码不能为空")
    @Size(max = 64, message = "教材编码长度不能超过64个字符")
    private String textbookCode;

    /** ISBN */
    @Size(max = 32, message = "ISBN长度不能超过32个字符")
    private String isbn;

    /** 教材名称 */
    @NotBlank(message = "教材名称不能为空")
    @Size(max = 200, message = "教材名称长度不能超过200个字符")
    private String title;

    /** 作者 */
    @Size(max = 100, message = "作者长度不能超过100个字符")
    private String author;

    /** 出版社 */
    @Size(max = 150, message = "出版社长度不能超过150个字符")
    private String publisher;

    /** 版次 */
    @Size(max = 50, message = "版次长度不能超过50个字符")
    private String edition;

    /** 单价 */
    @DecimalMin(value = "0", message = "单价不能为负数")
    private BigDecimal price;

    /** 教材类别 */
    @Size(max = 50, message = "教材类别长度不能超过50个字符")
    private String category;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    public Long getTextbookId() { return textbookId; }
    public void setTextbookId(Long textbookId) { this.textbookId = textbookId; }
    public String getTextbookCode() { return textbookCode; }
    public void setTextbookCode(String textbookCode) { this.textbookCode = textbookCode; }
    public String getIsbn() { return isbn; }
    public void setIsbn(String isbn) { this.isbn = isbn; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getPublisher() { return publisher; }
    public void setPublisher(String publisher) { this.publisher = publisher; }
    public String getEdition() { return edition; }
    public void setEdition(String edition) { this.edition = edition; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
