package com.yu.tpm.domain;

import java.math.BigDecimal;
import com.yu.common.annotation.Excel;
import com.yu.common.core.domain.base.BaseEntity;

/**
 * 教材目录对象 tpm_textbook（F9 首期）。
 */
public class TpmTextbook extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 教材ID */
    private Long textbookId;

    /** 教材编码 */
    @Excel(name = "教材编码")
    private String textbookCode;

    /** ISBN */
    @Excel(name = "ISBN")
    private String isbn;

    /** 教材名称 */
    @Excel(name = "教材名称")
    private String title;

    /** 作者 */
    @Excel(name = "作者")
    private String author;

    /** 出版社 */
    @Excel(name = "出版社")
    private String publisher;

    /** 版次 */
    @Excel(name = "版次")
    private String edition;

    /** 单价 */
    @Excel(name = "单价")
    private BigDecimal price;

    /** 教材类别 */
    @Excel(name = "教材类别")
    private String category;

    /** 状态（0正常 1停用） */
    @Excel(name = "状态", readConverterExp = "0=正常,1=停用")
    private String status;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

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
    public String getDelFlag() { return delFlag; }
    public void setDelFlag(String delFlag) { this.delFlag = delFlag; }
}
