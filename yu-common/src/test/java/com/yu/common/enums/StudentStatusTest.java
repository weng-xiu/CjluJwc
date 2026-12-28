package com.yu.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 学籍状态枚举测试：码值解析、展示文本与状态流转规则。
 */
class StudentStatusTest
{
    @Test
    @DisplayName("fromCode：按持久化码解析，未知与 null 返回 null")
    void fromCodeResolvesKnownAndUnknown()
    {
        for (StudentStatus s : StudentStatus.values())
        {
            assertEquals(s, StudentStatus.fromCode(s.getCode()));
        }
        assertNull(StudentStatus.fromCode("unknown"));
        assertNull(StudentStatus.fromCode(null));
    }

    @Test
    @DisplayName("code/info：展示文本与持久化码一一对应")
    void codeAndInfo()
    {
        assertEquals("待入学", StudentStatus.PENDING_ENROLLMENT.getInfo());
        assertEquals("在读", StudentStatus.ENROLLED.getInfo());
        assertEquals("休学", StudentStatus.SUSPENDED.getInfo());
        assertEquals("转专业", StudentStatus.TRANSFERRED.getInfo());
        assertEquals("退学", StudentStatus.WITHDRAWN.getInfo());
        assertEquals("已毕业", StudentStatus.GRADUATED.getInfo());
        assertEquals("pending_enrollment", StudentStatus.PENDING_ENROLLMENT.getCode());
    }

    @Test
    @DisplayName("canTransitionTo：待入学仅可到在读")
    void transitionFromPendingEnrollment()
    {
        assertTrue(StudentStatus.PENDING_ENROLLMENT.canTransitionTo(StudentStatus.ENROLLED));
        assertFalse(StudentStatus.PENDING_ENROLLMENT.canTransitionTo(StudentStatus.SUSPENDED));
        assertFalse(StudentStatus.PENDING_ENROLLMENT.canTransitionTo(StudentStatus.PENDING_ENROLLMENT));
    }

    @Test
    @DisplayName("canTransitionTo：在读可流转至休学/转专业/退学/毕业")
    void transitionFromEnrolled()
    {
        assertTrue(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.SUSPENDED));
        assertTrue(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.TRANSFERRED));
        assertTrue(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.WITHDRAWN));
        assertTrue(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.GRADUATED));
        assertFalse(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.ENROLLED));
        assertFalse(StudentStatus.ENROLLED.canTransitionTo(StudentStatus.PENDING_ENROLLMENT));
    }

    @Test
    @DisplayName("canTransitionTo：休学可复学/退学，转专业仅回在读，终态不可再流转")
    void transitionFromSuspendedTransferredAndTerminal()
    {
        assertTrue(StudentStatus.SUSPENDED.canTransitionTo(StudentStatus.ENROLLED));
        assertTrue(StudentStatus.SUSPENDED.canTransitionTo(StudentStatus.WITHDRAWN));
        assertFalse(StudentStatus.SUSPENDED.canTransitionTo(StudentStatus.GRADUATED));
        assertFalse(StudentStatus.SUSPENDED.canTransitionTo(StudentStatus.TRANSFERRED));

        assertTrue(StudentStatus.TRANSFERRED.canTransitionTo(StudentStatus.ENROLLED));
        assertFalse(StudentStatus.TRANSFERRED.canTransitionTo(StudentStatus.SUSPENDED));

        assertFalse(StudentStatus.WITHDRAWN.canTransitionTo(StudentStatus.ENROLLED));
        assertFalse(StudentStatus.GRADUATED.canTransitionTo(StudentStatus.ENROLLED));
    }
}
