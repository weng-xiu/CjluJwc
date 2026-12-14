package com.yu.sam.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
 * A-2 学籍学位域门户协作门面：只验证「逐方法原样委托」。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class SamPortalFacadeImplTest
{
    @Mock
    private SamCertificateServiceImpl samCertificateService;

    @Mock
    private SamGraduationReviewServiceImpl samGraduationReviewService;

    @Mock
    private SamStudentServiceImpl samStudentService;

    @Mock
    private SamStatusChangeServiceImpl samStatusChangeService;

    @Mock
    private SamThesisServiceImpl samThesisService;

    @Mock
    private SamThesisTopicServiceImpl samThesisTopicService;

    @Mock
    private SamDegreeReviewServiceImpl samDegreeReviewService;

    @Mock
    private SamWarningServiceImpl samWarningService;

    @InjectMocks
    private SamPortalFacadeImpl facade;

    @Test
    @DisplayName("学生、证书、毕业与预警方法原样委托")
    void studentCertificateGraduationMethods_delegate()
    {
        SamStudent student = new SamStudent();
        SamCertificate certificate = new SamCertificate();
        SamWarning warning = new SamWarning();
        SamDegreeReview review = new SamDegreeReview();
        when(samStudentService.selectSamStudentByUserId(1L)).thenReturn(student);
        when(samStudentService.selectSamStudentByStudentId(2L)).thenReturn(student);
        when(samCertificateService.selectSamCertificateList(any())).thenReturn(Collections.singletonList(certificate));
        when(samGraduationReviewService.preReview(2L)).thenReturn(Collections.emptyMap());
        when(samWarningService.selectSamWarningList(any())).thenReturn(Collections.singletonList(warning));
        when(samDegreeReviewService.simulateReview(2L)).thenReturn(review);

        assertSame(student, facade.selectSamStudentByUserId(1L));
        assertSame(student, facade.selectSamStudentByStudentId(2L));
        assertEquals(1, facade.selectSamCertificateList(new SamCertificate()).size());
        Map<String, Object> pre = facade.preReview(2L);
        assertEquals(0, pre.size());
        assertEquals(1, facade.selectSamWarningList(new SamWarning()).size());
        assertSame(review, facade.simulateReview(2L));
    }

    @Test
    @DisplayName("学籍异动方法原样委托")
    void statusChangeMethods_delegate()
    {
        SamStatusChange change = new SamStatusChange();
        when(samStatusChangeService.selectMyStatusChangeList(any())).thenReturn(Collections.singletonList(change));
        when(samStatusChangeService.traceChange(1L)).thenReturn(Collections.emptyMap());
        when(samStatusChangeService.cancelByApplicant(1L, "s")).thenReturn(1);
        when(samStatusChangeService.insertSamStatusChange(change)).thenReturn(1);
        when(samStatusChangeService.submitForApproval(1L)).thenReturn(1);
        when(samStatusChangeService.selectSamStatusChangeByChangeId(1L)).thenReturn(change);

        assertEquals(1, facade.selectMyStatusChangeList(new SamStatusChange()).size());
        assertEquals(0, facade.traceChange(1L).size());
        assertEquals(1, facade.cancelByApplicant(1L, "s"));
        assertEquals(1, facade.insertSamStatusChange(change));
        assertEquals(1, facade.submitForApproval(1L));
        assertSame(change, facade.selectSamStatusChangeByChangeId(1L));
    }

    @Test
    @DisplayName("论文与题目方法原样委托")
    void thesisMethods_delegate()
    {
        SamThesis thesis = new SamThesis();
        SamThesisTopic topic = new SamThesisTopic();
        when(samThesisService.chooseTopic(1L, 2L, "s")).thenReturn(thesis);
        when(samThesisService.selectSamThesisList(any())).thenReturn(Collections.singletonList(thesis));
        when(samThesisService.selectDetailWithProcess(3L)).thenReturn(thesis);
        when(samThesisService.submitStage(3L, "1", "t", "c", "a", "s")).thenReturn(1);
        when(samThesisService.selectSamThesisByThesisId(3L)).thenReturn(thesis);
        when(samThesisService.auditStage(3L, "1", true, 90D, "ok", "s")).thenReturn(1);
        when(samThesisService.recordCheck(3L, 10D, "a", "ok", "s")).thenReturn(1);
        when(samThesisService.archiveGrade(3L, 88D, 90D, "ok", "s")).thenReturn(1);
        when(samThesisTopicService.selectSamThesisTopicList(any())).thenReturn(Collections.singletonList(topic));

        assertSame(thesis, facade.chooseTopic(1L, 2L, "s"));
        assertEquals(1, facade.selectSamThesisList(new SamThesis()).size());
        assertSame(thesis, facade.selectDetailWithProcess(3L));
        assertEquals(1, facade.submitStage(3L, "1", "t", "c", "a", "s"));
        assertSame(thesis, facade.selectSamThesisByThesisId(3L));
        assertEquals(1, facade.auditStage(3L, "1", true, 90D, "ok", "s"));
        assertEquals(1, facade.recordCheck(3L, 10D, "a", "ok", "s"));
        assertEquals(1, facade.archiveGrade(3L, 88D, 90D, "ok", "s"));
        assertEquals(1, facade.selectSamThesisTopicList(new SamThesisTopic()).size());
        verify(samThesisService).auditStage(eq(3L), eq("1"), eq(true), eq(90D), eq("ok"), eq("s"));
    }
}
