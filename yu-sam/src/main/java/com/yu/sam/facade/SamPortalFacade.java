package com.yu.sam.facade;

import java.util.List;
import java.util.Map;

import com.yu.sam.domain.SamCertificate;
import com.yu.sam.domain.SamDegreeReview;
import com.yu.sam.domain.SamStatusChange;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.domain.SamThesisTopic;
import com.yu.sam.domain.SamWarning;

/**
 * 学籍学位域门户协作门面（A-2）。
 *
 * <p>门户只通过本门面使用学籍、异动、论文、毕业与预警能力，不再直接依赖
 * {@code com.yu.sam.service.impl} 下的具体实现。</p>
 *
 * @author cjlu
 */
public interface SamPortalFacade
{
    /**
     * 查询证书列表。
     *
     * @param query 查询条件
     * @return 证书列表
     */
    List<SamCertificate> selectSamCertificateList(SamCertificate query);

    /**
     * 毕业预审。
     *
     * @param studentId 学生 ID
     * @return 预审结果
     */
    Map<String, Object> preReview(Long studentId);

    /**
     * 按用户 ID 查询学生。
     *
     * @param userId 用户 ID
     * @return 学生
     */
    SamStudent selectSamStudentByUserId(Long userId);

    /**
     * 按学生 ID 查询学生。
     *
     * @param studentId 学生 ID
     * @return 学生
     */
    SamStudent selectSamStudentByStudentId(Long studentId);

    /**
     * 查询我的学籍异动申请。
     *
     * @param query 查询条件
     * @return 申请列表
     */
    List<SamStatusChange> selectMyStatusChangeList(SamStatusChange query);

    /**
     * 查询异动流程轨迹。
     *
     * @param changeId 异动 ID
     * @return 轨迹
     */
    Map<String, Object> traceChange(Long changeId);

    /**
     * 申请人撤销异动申请。
     *
     * @param changeId 异动 ID
     * @param operator 操作人
     * @return 影响行数
     */
    int cancelByApplicant(Long changeId, String operator);

    /**
     * 新增异动申请。
     *
     * @param change 异动申请
     * @return 影响行数
     */
    int insertSamStatusChange(SamStatusChange change);

    /**
     * 提交异动审批。
     *
     * @param changeId 异动 ID
     * @return 影响行数
     */
    int submitForApproval(Long changeId);

    /**
     * 按 ID 查询异动申请。
     *
     * @param changeId 异动 ID
     * @return 异动申请
     */
    SamStatusChange selectSamStatusChangeByChangeId(Long changeId);

    /**
     * 选题。
     *
     * @param studentId 学生 ID
     * @param topicId   题目 ID
     * @param operator  操作人
     * @return 论文
     */
    SamThesis chooseTopic(Long studentId, Long topicId, String operator);

    /**
     * 查询论文列表。
     *
     * @param query 查询条件
     * @return 论文列表
     */
    List<SamThesis> selectSamThesisList(SamThesis query);

    /**
     * 查询论文详情（含过程）。
     *
     * @param thesisId 论文 ID
     * @return 论文
     */
    SamThesis selectDetailWithProcess(Long thesisId);

    /**
     * 提交论文阶段材料。
     *
     * @param thesisId   论文 ID
     * @param stage      阶段
     * @param title      标题
     * @param content    内容
     * @param attachment 附件
     * @param operator   操作人
     * @return 影响行数
     */
    int submitStage(Long thesisId, String stage, String title, String content, String attachment, String operator);

    /**
     * 按 ID 查询论文。
     *
     * @param thesisId 论文 ID
     * @return 论文
     */
    SamThesis selectSamThesisByThesisId(Long thesisId);

    /**
     * 审核论文阶段。
     *
     * @param thesisId 论文 ID
     * @param stage    阶段
     * @param pass     是否通过
     * @param score    成绩
     * @param opinion  意见
     * @param operator 操作人
     * @return 影响行数
     */
    int auditStage(Long thesisId, String stage, boolean pass, Double score, String opinion, String operator);

    /**
     * 登记查重结果。
     *
     * @param thesisId  论文 ID
     * @param checkRate 查重率
     * @param attachment 附件
     * @param opinion   意见
     * @param operator  操作人
     * @return 影响行数
     */
    int recordCheck(Long thesisId, Double checkRate, String attachment, String opinion, String operator);

    /**
     * 归档成绩。
     *
     * @param thesisId      论文 ID
     * @param totalScore    总评
     * @param defenseScore  答辩成绩
     * @param opinion       意见
     * @param operator      操作人
     * @return 影响行数
     */
    int archiveGrade(Long thesisId, Double totalScore, Double defenseScore, String opinion, String operator);

    /**
     * 查询论文题目列表。
     *
     * @param query 查询条件
     * @return 题目列表
     */
    List<SamThesisTopic> selectSamThesisTopicList(SamThesisTopic query);

    /**
     * 学位审核模拟。
     *
     * @param studentId 学生 ID
     * @return 审核结果
     */
    SamDegreeReview simulateReview(Long studentId);

    /**
     * 查询预警列表。
     *
     * @param query 查询条件
     * @return 预警列表
     */
    List<SamWarning> selectSamWarningList(SamWarning query);
}
