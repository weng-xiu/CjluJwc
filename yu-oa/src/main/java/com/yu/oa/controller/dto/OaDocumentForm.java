package com.yu.oa.controller.dto;

import java.io.Serializable;
import java.util.List;
import com.yu.oa.domain.OaDocumentAttach;
import com.yu.oa.domain.OaDocumentCopy;

/**
 * 公文表单，只声明客户端可写字段。
 *
 * <p>发起人的三要素（originatorId/originatorName 由登录态写入）、documentStatus（insert 固定置草稿，
 * 提交/审批/驳回/撤回四处状态推进改写）、processInstanceId（Flowable 流程实例留痕）、
 * publishTime（审批通过时回写）全部由服务端维护，客户端可写即等于可伪造公文状态与流程归属，故剥离。
 * 附件与抄送明细保留：insert/update 会按明细重建子表。</p>
 */
public class OaDocumentForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 公文ID（编辑时必传） */
    private Long documentId;

    /** 文号 */
    private String documentNo;

    /** 标题 */
    private String title;

    /** 公文类型（0发文 1收文 2签报） */
    private String documentType;

    /** 密级（0公开 1内部 2秘密 3机密） */
    private String secretLevel;

    /** 紧急程度（0普通 1加急 2特急） */
    private String urgentLevel;

    /** 正文内容 */
    private String content;

    /** 附件URL（逗号分隔） */
    private String attachments;

    /** 发起部门ID */
    private Long originDeptId;

    /** 发起部门名称 */
    private String originDeptName;

    /** 状态（0正常 1停用） */
    private String status;

    /** 备注 */
    private String remark;

    /** 附件列表 */
    private List<OaDocumentAttach> attachList;

    /** 抄送列表 */
    private List<OaDocumentCopy> copyList;

    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }

    public String getDocumentNo() { return documentNo; }
    public void setDocumentNo(String documentNo) { this.documentNo = documentNo; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDocumentType() { return documentType; }
    public void setDocumentType(String documentType) { this.documentType = documentType; }

    public String getSecretLevel() { return secretLevel; }
    public void setSecretLevel(String secretLevel) { this.secretLevel = secretLevel; }

    public String getUrgentLevel() { return urgentLevel; }
    public void setUrgentLevel(String urgentLevel) { this.urgentLevel = urgentLevel; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getAttachments() { return attachments; }
    public void setAttachments(String attachments) { this.attachments = attachments; }

    public Long getOriginDeptId() { return originDeptId; }
    public void setOriginDeptId(Long originDeptId) { this.originDeptId = originDeptId; }

    public String getOriginDeptName() { return originDeptName; }
    public void setOriginDeptName(String originDeptName) { this.originDeptName = originDeptName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public List<OaDocumentAttach> getAttachList() { return attachList; }
    public void setAttachList(List<OaDocumentAttach> attachList) { this.attachList = attachList; }

    public List<OaDocumentCopy> getCopyList() { return copyList; }
    public void setCopyList(List<OaDocumentCopy> copyList) { this.copyList = copyList; }
}
