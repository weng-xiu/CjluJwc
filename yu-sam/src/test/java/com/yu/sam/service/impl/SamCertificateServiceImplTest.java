package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.GregorianCalendar;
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
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamCertificate;
import com.yu.sam.mapper.SamCertificateMapper;

/**
 * 证书编号服务单元测试（G5 覆盖率爬坡 · V6.53）。
 *
 * <p>纯 Mockito 隔离证书 Mapper，覆盖自动编号生成、唯一性校验、批量生成与年份解析。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamCertificateServiceImplTest {

    private static final String SCHOOL_CODE = "10489";
    private static final int SEQ_LEN = 4;

    @Mock
    private SamCertificateMapper samCertificateMapper;

    @InjectMocks
    private SamCertificateServiceImpl service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "schoolCode", SCHOOL_CODE);
        ReflectionTestUtils.setField(service, "seqLen", SEQ_LEN);
        when(samCertificateMapper.insertSamCertificate(any())).thenReturn(1);
        when(samCertificateMapper.updateSamCertificate(any())).thenReturn(1);
        when(samCertificateMapper.countByCertNumber(anyString(), isNull())).thenReturn(0);
        when(samCertificateMapper.selectMaxSeqByBucket(anyString(), eq(SEQ_LEN))).thenReturn(null);
    }

    private Date date(int year, int month, int day) {
        return new GregorianCalendar(year, month, day).getTime();
    }

    private SamCertificate certificate(String certNumber, String certType, String reissueType) {
        SamCertificate cert = new SamCertificate();
        cert.setCertNumber(certNumber);
        cert.setCertType(certType);
        cert.setReissueType(reissueType);
        return cert;
    }

    @Test
    @DisplayName("查询与删除直通 Mapper")
    void delegates() {
        when(samCertificateMapper.selectSamCertificateByCertId(1L)).thenReturn(new SamCertificate());
        when(samCertificateMapper.selectSamCertificateList(any())).thenReturn(Collections.singletonList(new SamCertificate()));
        when(samCertificateMapper.selectByStudentId(2L)).thenReturn(Collections.singletonList(new SamCertificate()));
        when(samCertificateMapper.deleteSamCertificateByCertId(1L)).thenReturn(1);
        when(samCertificateMapper.deleteSamCertificateByCertIds(any())).thenReturn(2);

        assertNotNull(service.selectSamCertificateByCertId(1L));
        assertEquals(1, service.selectSamCertificateList(new SamCertificate()).size());
        assertEquals(1, service.selectByStudentId(2L).size());
        assertEquals(1, service.deleteSamCertificateByCertId(1L));
        assertEquals(2, service.deleteSamCertificateByCertIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：编号为空自动生成，补办类型为空回填 0")
    void insertAutoNumber() {
        SamCertificate cert = certificate(null, "1", null);
        cert.setCertDate(date(2026, Calendar.MAY, 1));

        assertEquals(1, service.insertSamCertificate(cert));

        assertEquals("10489202610001", cert.getCertNumber());
        assertEquals("0", cert.getReissueType());
        assertNotNull(cert.getCreateTime());
        verify(samCertificateMapper).insertSamCertificate(cert);
    }

    @Test
    @DisplayName("新增：编号为空且未填发证日期时按当前年份分桶")
    void insertAutoNumberCurrentYear() {
        SamCertificate cert = certificate(null, "2", "0");

        service.insertSamCertificate(cert);

        String expectedPrefix = SCHOOL_CODE + Calendar.getInstance().get(Calendar.YEAR) + "2";
        assertTrue(cert.getCertNumber().startsWith(expectedPrefix));
        assertEquals("0001", cert.getCertNumber().substring(expectedPrefix.length()));
    }

    @Test
    @DisplayName("新增：编号已存在时自增下一位")
    void insertAutoNumberCollision() {
        SamCertificate cert = certificate(null, "1", "0");
        cert.setCertDate(date(2026, Calendar.JANUARY, 1));
        when(samCertificateMapper.countByCertNumber(anyString(), isNull())).thenReturn(1, 0);

        service.insertSamCertificate(cert);

        assertEquals("10489202610002", cert.getCertNumber());
    }

    @Test
    @DisplayName("新增：手工编号已存在拒绝，未占用则保留原值")
    void insertManualNumber() {
        SamCertificate duplicate = certificate("EXIST", "1", "0");
        when(samCertificateMapper.countByCertNumber("EXIST", null)).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.insertSamCertificate(duplicate));

        when(samCertificateMapper.countByCertNumber("NEW", null)).thenReturn(0);
        SamCertificate fresh = certificate("NEW", "1", "0");
        assertEquals(1, service.insertSamCertificate(fresh));
        assertEquals("NEW", fresh.getCertNumber());
        verify(samCertificateMapper, never()).selectMaxSeqByBucket(anyString(), eq(SEQ_LEN));
    }

    @Test
    @DisplayName("修改：编号被其他证书占用拒绝；未占用或为空则放行")
    void update() {
        SamCertificate duplicate = certificate("DUP", "1", "0");
        duplicate.setCertId(7L);
        when(samCertificateMapper.countByCertNumber("DUP", 7L)).thenReturn(1);
        assertThrows(ServiceException.class, () -> service.updateSamCertificate(duplicate));

        SamCertificate ok = certificate("FREE", "1", "0");
        ok.setCertId(7L);
        when(samCertificateMapper.countByCertNumber("FREE", 7L)).thenReturn(0);
        assertEquals(1, service.updateSamCertificate(ok));
        assertNotNull(ok.getUpdateTime());

        SamCertificate blank = certificate("  ", "1", "0");
        assertEquals(1, service.updateSamCertificate(blank));
        verify(samCertificateMapper, never()).countByCertNumber(eq("  "), any());
    }

    @Test
    @DisplayName("编号预览：指定年份按分桶取下一个流水号")
    void previewWithYear() {
        when(samCertificateMapper.selectMaxSeqByBucket("1048920272", SEQ_LEN)).thenReturn(5L);

        assertEquals("10489202720006", service.previewCertNumber("2", 2027));
    }

    @Test
    @DisplayName("编号预览：年份为空用当前年，类型为空按 9 处理")
    void previewDefaults() {
        String number = service.previewCertNumber(null, null);
        String expectedPrefix = SCHOOL_CODE + Calendar.getInstance().get(Calendar.YEAR) + "9";
        assertTrue(number.startsWith(expectedPrefix));
    }

    @Test
    @DisplayName("批量生成：未选择证书类型拒绝")
    void batchGenerateWithoutType() {
        assertThrows(ServiceException.class, () -> service.batchGenerateCertificates("  ", "2026", "admin"));
        verify(samCertificateMapper, never()).selectStudentsWithoutCert(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("批量生成：按毕业审核通过学生逐条生成证书并统计")
    void batchGenerateSuccess() {
        Map<String, Object> first = new HashMap<>();
        first.put("studentId", 1L);
        first.put("majorId", "3");
        first.put("educationLevel", null);
        Map<String, Object> second = new HashMap<>();
        second.put("studentId", "2");
        second.put("majorId", 4L);
        second.put("educationLevel", "1");
        when(samCertificateMapper.selectStudentsWithoutCert("1", "1", "2026"))
                .thenReturn(Arrays.asList(first, second));

        Map<String, Object> result = service.batchGenerateCertificates("1", "2026", "admin");

        assertEquals("1", result.get("certType"));
        assertEquals(2, result.get("candidates"));
        assertEquals(2, result.get("generated"));

        ArgumentCaptor<SamCertificate> captor = ArgumentCaptor.forClass(SamCertificate.class);
        verify(samCertificateMapper, times(2)).insertSamCertificate(captor.capture());
        SamCertificate c1 = captor.getAllValues().get(0);
        assertEquals(Long.valueOf(1L), c1.getStudentId());
        assertEquals(Long.valueOf(3L), c1.getMajorId());
        assertNull(c1.getEducationLevel());
        assertEquals("0", c1.getIsIssued());
        assertEquals("0", c1.getStatus());
        assertEquals("0", c1.getReissueType());
        assertEquals("admin", c1.getCreateBy());
        assertNotNull(c1.getCertDate());
        assertTrue(c1.getCertNumber().startsWith(SCHOOL_CODE + Calendar.getInstance().get(Calendar.YEAR) + "1"));

        SamCertificate c2 = captor.getAllValues().get(1);
        assertEquals(Long.valueOf(2L), c2.getStudentId());
        assertEquals(Long.valueOf(4L), c2.getMajorId());
        assertEquals("1", c2.getEducationLevel());
    }

    @Test
    @DisplayName("批量生成：无候选学生时生成数为 0，非法 ID 解析为 null")
    void batchGenerateEmptyAndInvalidId() {
        when(samCertificateMapper.selectStudentsWithoutCert("1", "1", null)).thenReturn(Collections.emptyList());
        Map<String, Object> result = service.batchGenerateCertificates("1", null, "admin");
        assertEquals(0, result.get("candidates"));
        assertEquals(0, result.get("generated"));

        Map<String, Object> invalid = new HashMap<>();
        invalid.put("studentId", "abc");
        invalid.put("majorId", "xyz");
        when(samCertificateMapper.selectStudentsWithoutCert("1", "1", null))
                .thenReturn(Collections.singletonList(invalid));
        service.batchGenerateCertificates("1", null, "admin");

        ArgumentCaptor<SamCertificate> captor = ArgumentCaptor.forClass(SamCertificate.class);
        verify(samCertificateMapper).insertSamCertificate(captor.capture());
        assertNull(captor.getValue().getStudentId());
        assertNull(captor.getValue().getMajorId());
    }

    @Test
    @DisplayName("编号生成：分桶流水号为空从 1 开始，左补零到配置位数")
    void generateNumberPadding() {
        ReflectionTestUtils.setField(service, "seqLen", 2);
        when(samCertificateMapper.selectMaxSeqByBucket("1048920261", 2)).thenReturn(null);

        assertEquals("104892026101", service.previewCertNumber("1", 2026));
    }
}
