package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamCertReissueApply;
import com.yu.sam.domain.SamCertificate;
import com.yu.sam.mapper.SamCertReissueApplyMapper;
import com.yu.sam.mapper.SamCertificateMapper;
import com.yu.sam.mapper.SamWarningDataMapper;
import com.yu.sam.service.impl.SamCertificateServiceImpl;
import com.yu.system.domain.SysMessage;
import com.yu.system.notify.MessagePushedEvent;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 证书补办申请服务单元测试（G5 覆盖率爬坡 · V6.52）。
 *
 * <p>纯 Mockito 隔离三类 Mapper、证书服务与通知事件，覆盖提交校验、受理生成补办证书、
 * 驳回与消息推送兜底。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamCertReissueApplyServiceImplTest {

    private static final Long APPLY_ID = 100L;
    private static final Long STUDENT_ID = 200L;
    private static final Long ORIG_CERT_ID = 50L;
    private static final Long NEW_CERT_ID = 77L;

    @Mock
    private SamCertReissueApplyMapper samCertReissueApplyMapper;

    @Mock
    private SamCertificateMapper samCertificateMapper;

    @Mock
    private SamWarningDataMapper samWarningDataMapper;

    @Mock
    private SamCertificateServiceImpl samCertificateService;

    @Mock
    private SystemCollaborationFacade sysMessageService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private SamCertReissueApplyServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samCertReissueApplyMapper.insertSamCertReissueApply(any())).thenReturn(1);
        when(samCertReissueApplyMapper.updateSamCertReissueApply(any())).thenReturn(1);
    }

    private SamCertReissueApply apply(String status, String reason) {
        SamCertReissueApply apply = new SamCertReissueApply();
        apply.setApplyId(APPLY_ID);
        apply.setStudentId(STUDENT_ID);
        apply.setOrigCertId(ORIG_CERT_ID);
        apply.setReason(reason);
        apply.setApplyStatus(status);
        apply.setCreateBy("student1");
        return apply;
    }

    private SamCertificate cert(String reissueType) {
        SamCertificate cert = new SamCertificate();
        cert.setCertId(ORIG_CERT_ID);
        cert.setStudentId(STUDENT_ID);
        cert.setCertType("1");
        cert.setMajorId(3L);
        cert.setEducationLevel("1");
        cert.setCertNumber("OLD-1");
        cert.setReissueType(reissueType);
        return cert;
    }

    private Map<String, Object> contact(Object userId) {
        Map<String, Object> contact = new HashMap<>();
        contact.put("userId", userId);
        return contact;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void delegates() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samCertReissueApplyMapper.selectSamCertReissueApplyList(any()))
                .thenReturn(Collections.singletonList(apply("0", "遗失")));
        when(samCertReissueApplyMapper.selectCertsByStudentId(STUDENT_ID))
                .thenReturn(Collections.singletonList(apply("1", "遗失")));
        when(samCertReissueApplyMapper.deleteSamCertReissueApplyByApplyIds(any())).thenReturn(1);

        assertNotNull(service.selectSamCertReissueApplyByApplyId(APPLY_ID));
        assertEquals(1, service.selectSamCertReissueApplyList(new SamCertReissueApply()).size());
        assertEquals(1, service.selectCertsForStudent(STUDENT_ID).size());
        assertEquals(1, service.deleteSamCertReissueApplyByApplyIds(new Long[] { APPLY_ID }));
    }

    @Test
    @DisplayName("提交申请：学生/原证书为空拒绝")
    void submitMissingFields() {
        SamCertReissueApply noStudent = new SamCertReissueApply();
        noStudent.setOrigCertId(ORIG_CERT_ID);
        assertThrows(ServiceException.class, () -> service.submitApply(noStudent));

        SamCertReissueApply noCert = new SamCertReissueApply();
        noCert.setStudentId(STUDENT_ID);
        assertThrows(ServiceException.class, () -> service.submitApply(noCert));
    }

    @Test
    @DisplayName("提交申请：原证书不存在/不属于该生/已补办/原因为空/重复待受理逐项拒绝")
    void submitValidation() {
        SamCertReissueApply apply = apply(null, "遗失");

        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.submitApply(apply));

        SamCertificate otherStudent = cert("0");
        otherStudent.setStudentId(999L);
        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(otherStudent);
        assertThrows(ServiceException.class, () -> service.submitApply(apply));

        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(cert("1"));
        assertThrows(ServiceException.class, () -> service.submitApply(apply));

        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(cert("0"));
        SamCertReissueApply blankReason = apply(null, "  ");
        assertThrows(ServiceException.class, () -> service.submitApply(blankReason));

        when(samCertReissueApplyMapper.countPendingByOrigCertId(ORIG_CERT_ID)).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.submitApply(apply));
    }

    @Test
    @DisplayName("提交申请：校验通过置待受理并落库")
    void submitSuccess() {
        SamCertReissueApply apply = apply(null, "遗失补办");
        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(cert("0"));
        when(samCertReissueApplyMapper.countPendingByOrigCertId(ORIG_CERT_ID)).thenReturn(0);

        assertEquals(1, service.submitApply(apply));

        assertEquals("0", apply.getApplyStatus());
        assertNotNull(apply.getCreateTime());
        assertEquals("student1", apply.getCreateBy());
        verify(samCertReissueApplyMapper).insertSamCertReissueApply(apply);
    }

    @Test
    @DisplayName("受理：申请不存在/非待受理/原证书缺失拒绝")
    void approveValidation() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.approve(APPLY_ID, "同意", "admin"));

        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("1", "遗失"));
        assertThrows(ServiceException.class, () -> service.approve(APPLY_ID, "同意", "admin"));

        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.approve(APPLY_ID, "同意", "admin"));
    }

    @Test
    @DisplayName("受理通过：以原证书为模板生成补办证书、回写申请并通知学生")
    void approveSuccess() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        SamCertificate orig = cert("0");
        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(orig);
        doAnswer(invocation -> {
            SamCertificate reissue = invocation.getArgument(0);
            reissue.setCertId(NEW_CERT_ID);
            reissue.setCertNumber("NEW-77");
            return 1;
        }).when(samCertificateService).insertSamCertificate(any());
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L));

        assertEquals(1, service.approve(APPLY_ID, "材料齐全", "admin"));

        ArgumentCaptor<SamCertificate> certCaptor = ArgumentCaptor.forClass(SamCertificate.class);
        verify(samCertificateService).insertSamCertificate(certCaptor.capture());
        SamCertificate reissue = certCaptor.getValue();
        assertEquals(STUDENT_ID, reissue.getStudentId());
        assertEquals("1", reissue.getCertType());
        assertEquals(Long.valueOf(3L), reissue.getMajorId());
        assertEquals("1", reissue.getEducationLevel());
        assertEquals("0", reissue.getIsIssued());
        assertEquals("0", reissue.getStatus());
        assertEquals("1", reissue.getReissueType());
        assertEquals(ORIG_CERT_ID, reissue.getCertSourceId());
        assertEquals("admin", reissue.getCreateBy());
        assertNotNull(reissue.getCertDate());
        assertTrue(reissue.getRemark().contains("补办申请" + APPLY_ID));
        assertTrue(reissue.getRemark().contains("OLD-1"));

        ArgumentCaptor<SamCertReissueApply> applyCaptor = ArgumentCaptor.forClass(SamCertReissueApply.class);
        verify(samCertReissueApplyMapper).updateSamCertReissueApply(applyCaptor.capture());
        SamCertReissueApply update = applyCaptor.getValue();
        assertEquals("1", update.getApplyStatus());
        assertEquals(NEW_CERT_ID, update.getNewCertId());
        assertEquals("admin", update.getAuditBy());
        assertEquals("材料齐全", update.getAuditOpinion());
        assertNotNull(update.getAuditTime());
        assertNotNull(update.getUpdateTime());

        ArgumentCaptor<MessagePushedEvent> eventCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        SysMessage msg = eventCaptor.getValue().getMessage();
        assertEquals(Long.valueOf(9L), msg.getReceiverId());
        assertEquals("certReissue", msg.getBusinessType());
        assertEquals(STUDENT_ID, msg.getBusinessId());
        assertTrue(msg.getContent().contains("NEW-77"));
    }

    @Test
    @DisplayName("受理通过：联系信息缺失/未关联账号/查询异常均不影响主流程")
    void approveNotifyBranches() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samCertificateMapper.selectSamCertificateByCertId(ORIG_CERT_ID)).thenReturn(cert("0"));

        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(null);
        assertEquals(1, service.approve(APPLY_ID, "同意", "admin"));

        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(null));
        assertEquals(1, service.approve(APPLY_ID, "同意", "admin"));

        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenThrow(new RuntimeException("db down"));
        assertEquals(1, service.approve(APPLY_ID, "同意", "admin"));

        verify(eventPublisher, never()).publishEvent(any(MessagePushedEvent.class));
    }

    @Test
    @DisplayName("驳回：申请不存在或非待受理拒绝")
    void rejectValidation() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.reject(APPLY_ID, "材料不全", "admin"));

        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("2", "遗失"));
        assertThrows(ServiceException.class, () -> service.reject(APPLY_ID, "材料不全", "admin"));
    }

    @Test
    @DisplayName("驳回成功：置驳回状态，意见为空时通知文案回退为「无」")
    void rejectWithoutOpinion() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L));

        assertEquals(1, service.reject(APPLY_ID, "  ", "admin"));

        ArgumentCaptor<SamCertReissueApply> captor = ArgumentCaptor.forClass(SamCertReissueApply.class);
        verify(samCertReissueApplyMapper).updateSamCertReissueApply(captor.capture());
        assertEquals("2", captor.getValue().getApplyStatus());
        assertEquals("admin", captor.getValue().getAuditBy());

        ArgumentCaptor<MessagePushedEvent> eventCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertTrue(eventCaptor.getValue().getMessage().getContent().contains("原因：无"));
    }

    @Test
    @DisplayName("驳回成功：带意见透传到通知文案")
    void rejectWithOpinion() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L));

        assertEquals(1, service.reject(APPLY_ID, "材料不全", "admin"));

        ArgumentCaptor<MessagePushedEvent> eventCaptor = ArgumentCaptor.forClass(MessagePushedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertTrue(eventCaptor.getValue().getMessage().getContent().contains("材料不全"));
    }

    @Test
    @DisplayName("驳回：消息发送异常被吞掉，仍返回更新行数")
    void rejectNotifyFailure() {
        when(samCertReissueApplyMapper.selectSamCertReissueApplyByApplyId(APPLY_ID))
                .thenReturn(apply("0", "遗失"));
        when(samWarningDataMapper.selectStudentContact(STUDENT_ID)).thenReturn(contact(9L));
        doThrow(new RuntimeException("mq down")).when(eventPublisher).publishEvent(any(Object.class));

        assertEquals(1, service.reject(APPLY_ID, "材料不全", "admin"));
    }
}
