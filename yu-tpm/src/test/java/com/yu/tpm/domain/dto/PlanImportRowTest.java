package com.yu.tpm.domain.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 培养方案导入行 DTO 单元测试（G5 覆盖率爬坡 · V6.59）。
 *
 * <p>覆盖无参构造与全部字段读写，保障 Excel 导入列映射稳定。</p>
 */
class PlanImportRowTest {

    @Test
    @DisplayName("无参构造字段默认为空")
    void defaults() {
        PlanImportRow row = new PlanImportRow();
        assertNull(row.getPlanName());
        assertNull(row.getMajorCode());
        assertNull(row.getEducationLevel());
        assertNull(row.getPlanYear());
        assertNull(row.getTotalCredits());
        assertNull(row.getVersion());
        assertNull(row.getCourseCodes());
    }

    @Test
    @DisplayName("全部字段读写一致")
    void roundTrip() {
        PlanImportRow row = new PlanImportRow();
        row.setPlanName("计算机科学与技术培养方案");
        row.setMajorCode("CS");
        row.setEducationLevel("本科");
        row.setPlanYear("2026");
        row.setTotalCredits(160.0);
        row.setVersion("V1");
        row.setCourseCodes("CS101,CS102");

        assertEquals("计算机科学与技术培养方案", row.getPlanName());
        assertEquals("CS", row.getMajorCode());
        assertEquals("本科", row.getEducationLevel());
        assertEquals("2026", row.getPlanYear());
        assertEquals(160.0, row.getTotalCredits());
        assertEquals("V1", row.getVersion());
        assertEquals("CS101,CS102", row.getCourseCodes());
    }
}
