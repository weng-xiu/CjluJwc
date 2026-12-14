package com.yu.sam.facade;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.yu.sam.domain.SamCertificate;
import com.yu.sam.domain.SamDegreeReview;
import com.yu.sam.domain.SamStatusChange;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.domain.SamThesisTopic;
import com.yu.sam.domain.SamWarning;
import com.yu.sam.service.impl.SamCertificateServiceImpl;
import com.yu.sam.service.impl.SamDegreeReviewServiceImpl;
import com.yu.sam.service.impl.SamGraduationReviewServiceImpl;
import com.yu.sam.service.impl.SamStatusChangeServiceImpl;
import com.yu.sam.service.impl.SamStudentServiceImpl;
import com.yu.sam.service.impl.SamThesisServiceImpl;
import com.yu.sam.service.impl.SamThesisTopicServiceImpl;
import com.yu.sam.service.impl.SamWarningServiceImpl;

/**
 * 学籍学位域门户协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SamPortalFacadeImpl implements SamPortalFacade
{
    @Autowired
    private SamCertificateServiceImpl samCertificateService;

    @Autowired
    private SamGraduationReviewServiceImpl samGraduationReviewService;

    @Autowired
    private SamStudentServiceImpl samStudentService;

    @Autowired
    private SamStatusChangeServiceImpl samStatusChangeService;

    @Autowired
    private SamThesisServiceImpl samThesisService;

    @Autowired
    private SamThesisTopicServiceImpl samThesisTopicService;

    @Autowired
    private SamDegreeReviewServiceImpl samDegreeReviewService;

    @Autowired
    private SamWarningServiceImpl samWarningService;

    @Override
    public List<SamCertificate> selectSamCertificateList(SamCertificate query)
    {
        return samCertificateService.selectSamCertificateList(query);
    }

    @Override
    public Map<String, Object> preReview(Long studentId)
    {
        return samGraduationReviewService.preReview(studentId);
    }

    @Override
    public SamStudent selectSamStudentByUserId(Long userId)
    {
        return samStudentService.selectSamStudentByUserId(userId);
    }

    @Override
    public SamStudent selectSamStudentByStudentId(Long studentId)
    {
        return samStudentService.selectSamStudentByStudentId(studentId);
    }

    @Override
    public List<SamStatusChange> selectMyStatusChangeList(SamStatusChange query)
    {
        return samStatusChangeService.selectMyStatusChangeList(query);
    }

    @Override
    public Map<String, Object> traceChange(Long changeId)
    {
        return samStatusChangeService.traceChange(changeId);
    }

    @Override
    public int cancelByApplicant(Long changeId, String operator)
    {
        return samStatusChangeService.cancelByApplicant(changeId, operator);
    }

    @Override
    public int insertSamStatusChange(SamStatusChange change)
    {
        return samStatusChangeService.insertSamStatusChange(change);
    }

    @Override
    public int submitForApproval(Long changeId)
    {
        return samStatusChangeService.submitForApproval(changeId);
    }

    @Override
    public SamStatusChange selectSamStatusChangeByChangeId(Long changeId)
    {
        return samStatusChangeService.selectSamStatusChangeByChangeId(changeId);
    }

    @Override
    public SamThesis chooseTopic(Long studentId, Long topicId, String operator)
    {
        return samThesisService.chooseTopic(studentId, topicId, operator);
    }

    @Override
    public List<SamThesis> selectSamThesisList(SamThesis query)
    {
        return samThesisService.selectSamThesisList(query);
    }

    @Override
    public SamThesis selectDetailWithProcess(Long thesisId)
    {
        return samThesisService.selectDetailWithProcess(thesisId);
    }

    @Override
    public int submitStage(Long thesisId, String stage, String title, String content, String attachment, String operator)
    {
        return samThesisService.submitStage(thesisId, stage, title, content, attachment, operator);
    }

    @Override
    public SamThesis selectSamThesisByThesisId(Long thesisId)
    {
        return samThesisService.selectSamThesisByThesisId(thesisId);
    }

    @Override
    public int auditStage(Long thesisId, String stage, boolean pass, Double score, String opinion, String operator)
    {
        return samThesisService.auditStage(thesisId, stage, pass, score, opinion, operator);
    }

    @Override
    public int recordCheck(Long thesisId, Double checkRate, String attachment, String opinion, String operator)
    {
        return samThesisService.recordCheck(thesisId, checkRate, attachment, opinion, operator);
    }

    @Override
    public int archiveGrade(Long thesisId, Double totalScore, Double defenseScore, String opinion, String operator)
    {
        return samThesisService.archiveGrade(thesisId, totalScore, defenseScore, opinion, operator);
    }

    @Override
    public List<SamThesisTopic> selectSamThesisTopicList(SamThesisTopic query)
    {
        return samThesisTopicService.selectSamThesisTopicList(query);
    }

    @Override
    public SamDegreeReview simulateReview(Long studentId)
    {
        return samDegreeReviewService.simulateReview(studentId);
    }

    @Override
    public List<SamWarning> selectSamWarningList(SamWarning query)
    {
        return samWarningService.selectSamWarningList(query);
    }
}
