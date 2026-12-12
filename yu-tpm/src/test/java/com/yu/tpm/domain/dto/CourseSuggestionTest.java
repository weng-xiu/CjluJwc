package com.yu.tpm.domain.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 替代课程建议 DTO 单元测试（G5 覆盖率爬坡 · V6.59）。
 *
 * <p>覆盖无参构造与全部字段读写，防止序列化/反序列化字段漂移。</p>
 */
class CourseSuggestionTest {

    @Test
    @DisplayName("无参构造字段默认为空")
    void defaults() {
        CourseSuggestion suggestion = new CourseSuggestion();
        assertNull(suggestion.getCourseOfferingId());
        assertNull(suggestion.getCourseName());
        assertNull(suggestion.getTeacherName());
        assertNull(suggestion.getScheduleDesc());
        assertNull(suggestion.getCredit());
        assertNull(suggestion.getMaxStudents());
        assertNull(suggestion.getEnrolledCount());
    }

    @Test
    @DisplayName("全部字段读写一致")
    void roundTrip() {
        CourseSuggestion suggestion = new CourseSuggestion();
        suggestion.setCourseOfferingId(1L);
        suggestion.setCourseName("数据结构");
        suggestion.setTeacherName("王老师");
        suggestion.setScheduleDesc("周三 1-2 节");
        suggestion.setCredit(4.0);
        suggestion.setMaxStudents(60);
        suggestion.setEnrolledCount(45);

        assertEquals(1L, suggestion.getCourseOfferingId());
        assertEquals("数据结构", suggestion.getCourseName());
        assertEquals("王老师", suggestion.getTeacherName());
        assertEquals("周三 1-2 节", suggestion.getScheduleDesc());
        assertEquals(4.0, suggestion.getCredit());
        assertEquals(60, suggestion.getMaxStudents());
        assertEquals(45, suggestion.getEnrolledCount());
    }
}
