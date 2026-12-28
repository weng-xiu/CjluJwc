package com.yu.common.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 教师账号状态枚举测试：码值/展示文本与状态流转规则。
 */
class TeacherAccountStatusTest
{
    @Test
    @DisplayName("code/info：每种状态码值与文案正确")
    void codeAndInfo()
    {
        assertEquals("pending_entry", TeacherAccountStatus.PENDING_ENTRY.getCode());
        assertEquals("待入职", TeacherAccountStatus.PENDING_ENTRY.getInfo());
        assertEquals("active", TeacherAccountStatus.ACTIVE.getCode());
        assertEquals("在职", TeacherAccountStatus.ACTIVE.getInfo());
        assertEquals("请假", TeacherAccountStatus.ON_LEAVE.getInfo());
        assertEquals("调岗", TeacherAccountStatus.TRANSFERRED.getInfo());
        assertEquals("离职", TeacherAccountStatus.RESIGNED.getInfo());
        assertEquals("退休", TeacherAccountStatus.RETIRED.getInfo());
    }

    @Test
    @DisplayName("canTransitionTo：待入职仅可到在职")
    void transitionFromPendingEntry()
    {
        assertTrue(TeacherAccountStatus.PENDING_ENTRY.canTransitionTo(TeacherAccountStatus.ACTIVE));
        assertFalse(TeacherAccountStatus.PENDING_ENTRY.canTransitionTo(TeacherAccountStatus.ON_LEAVE));
    }

    @Test
    @DisplayName("canTransitionTo：在职可到请假/调岗/离职/退休")
    void transitionFromActive()
    {
        assertTrue(TeacherAccountStatus.ACTIVE.canTransitionTo(TeacherAccountStatus.ON_LEAVE));
        assertTrue(TeacherAccountStatus.ACTIVE.canTransitionTo(TeacherAccountStatus.TRANSFERRED));
        assertTrue(TeacherAccountStatus.ACTIVE.canTransitionTo(TeacherAccountStatus.RESIGNED));
        assertTrue(TeacherAccountStatus.ACTIVE.canTransitionTo(TeacherAccountStatus.RETIRED));
        assertFalse(TeacherAccountStatus.ACTIVE.canTransitionTo(TeacherAccountStatus.ACTIVE));
    }

    @Test
    @DisplayName("canTransitionTo：请假/调岗可回在职或离职，离职/退休为终态")
    void transitionFromLeaveTransferredAndTerminal()
    {
        assertTrue(TeacherAccountStatus.ON_LEAVE.canTransitionTo(TeacherAccountStatus.ACTIVE));
        assertTrue(TeacherAccountStatus.ON_LEAVE.canTransitionTo(TeacherAccountStatus.RESIGNED));
        assertFalse(TeacherAccountStatus.ON_LEAVE.canTransitionTo(TeacherAccountStatus.RETIRED));

        assertTrue(TeacherAccountStatus.TRANSFERRED.canTransitionTo(TeacherAccountStatus.ACTIVE));
        assertTrue(TeacherAccountStatus.TRANSFERRED.canTransitionTo(TeacherAccountStatus.RESIGNED));
        assertFalse(TeacherAccountStatus.TRANSFERRED.canTransitionTo(TeacherAccountStatus.ON_LEAVE));

        assertFalse(TeacherAccountStatus.RESIGNED.canTransitionTo(TeacherAccountStatus.ACTIVE));
        assertFalse(TeacherAccountStatus.RETIRED.canTransitionTo(TeacherAccountStatus.ACTIVE));
    }
}
