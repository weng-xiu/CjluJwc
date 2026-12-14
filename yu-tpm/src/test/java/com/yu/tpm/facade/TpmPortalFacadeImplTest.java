package com.yu.tpm.facade;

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

import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmScheduleAdjustment;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;
import com.yu.tpm.service.impl.BrmBorrowFlowServiceImpl;
import com.yu.tpm.service.impl.TpmCourseOfferingServiceImpl;
import com.yu.tpm.service.impl.TpmScheduleAdjustmentServiceImpl;
import com.yu.tpm.service.impl.TpmScheduleServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionEnrollmentServiceImpl;
import com.yu.tpm.service.impl.TpmSelectionRoundServiceImpl;

/**
 * A-2 教务域门户协作门面：只验证「逐方法原样委托」。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class TpmPortalFacadeImplTest
{
    @Mock
    private TpmScheduleAdjustmentServiceImpl tpmScheduleAdjustmentService;

    @Mock
    private TpmScheduleServiceImpl tpmScheduleService;

    @Mock
    private TpmCourseOfferingServiceImpl tpmCourseOfferingService;

    @Mock
    private BrmBorrowFlowServiceImpl brmBorrowFlowService;

    @Mock
    private TpmSelectionEnrollmentServiceImpl tpmSelectionEnrollmentService;

    @Mock
    private TpmSelectionRoundServiceImpl tpmSelectionRoundService;

    @InjectMocks
    private TpmPortalFacadeImpl facade;

    @Test
    @DisplayName("调停课与课表方法原样委托")
    void scheduleMethods_delegate()
    {
        TpmScheduleAdjustment adjustment = new TpmScheduleAdjustment();
        TpmSchedule schedule = new TpmSchedule();
        when(tpmScheduleAdjustmentService.selectTpmScheduleAdjustmentList(any()))
                .thenReturn(Collections.singletonList(adjustment));
        when(tpmScheduleAdjustmentService.insertTpmScheduleAdjustment(adjustment)).thenReturn(1);
        when(tpmScheduleAdjustmentService.selectTpmScheduleAdjustmentByAdjustId(1L)).thenReturn(adjustment);
        when(tpmScheduleAdjustmentService.cancelByApplicant(1L, "s")).thenReturn(1);
        when(tpmScheduleService.selectTpmScheduleList(any())).thenReturn(Collections.singletonList(schedule));
        when(tpmScheduleService.selectTpmScheduleByScheduleId(2L)).thenReturn(schedule);
        when(tpmScheduleService.selectStudentScheduleList(3L, 4L)).thenReturn(Collections.singletonList(schedule));

        assertEquals(1, facade.selectTpmScheduleAdjustmentList(new TpmScheduleAdjustment()).size());
        assertEquals(1, facade.insertTpmScheduleAdjustment(adjustment));
        assertSame(adjustment, facade.selectTpmScheduleAdjustmentByAdjustId(1L));
        assertEquals(1, facade.cancelByApplicant(1L, "s"));
        facade.approve(1L, "ok");
        facade.reject(1L, "no");
        assertEquals(1, facade.selectTpmScheduleList(new TpmSchedule()).size());
        assertSame(schedule, facade.selectTpmScheduleByScheduleId(2L));
        assertEquals(1, facade.selectStudentScheduleList(3L, 4L).size());
        verify(tpmScheduleAdjustmentService).approve(1L, "ok");
        verify(tpmScheduleAdjustmentService).reject(1L, "no");
    }

    @Test
    @DisplayName("开课、借用流程与选课方法原样委托")
    void offeringBorrowSelectionMethods_delegate()
    {
        TpmCourseOffering offering = new TpmCourseOffering();
        BrmClassroomBorrow borrow = new BrmClassroomBorrow();
        TpmSelectionEnrollment enrollment = new TpmSelectionEnrollment();
        TpmSelectionRound round = new TpmSelectionRound();
        ConflictWarning warning = new ConflictWarning();
        AjaxResult ok = AjaxResult.success();
        when(tpmCourseOfferingService.selectTpmCourseOfferingByOfferingId(1L)).thenReturn(offering);
        when(tpmCourseOfferingService.selectTpmCourseOfferingListForPortal(any()))
                .thenReturn(Collections.singletonList(offering));
        when(tpmCourseOfferingService.selectTpmCourseOfferingList(any())).thenReturn(Collections.singletonList(offering));
        when(brmBorrowFlowService.submit(2L)).thenReturn(borrow);
        when(brmBorrowFlowService.trace(2L)).thenReturn(Collections.emptyMap());
        when(tpmSelectionEnrollmentService.checkSelectionConflicts(3L, 1L, 4L))
                .thenReturn(Collections.singletonList(warning));
        when(tpmSelectionEnrollmentService.enrollWithValidation(3L, 1L, 4L)).thenReturn(ok);
        when(tpmSelectionEnrollmentService.insertTpmSelectionEnrollment(enrollment)).thenReturn(1);
        when(tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(any()))
                .thenReturn(Collections.singletonList(enrollment));
        when(tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentByEnrollId(5L)).thenReturn(enrollment);
        when(tpmSelectionEnrollmentService.deleteTpmSelectionEnrollmentByEnrollId(5L)).thenReturn(1);
        when(tpmSelectionRoundService.selectTpmSelectionRoundList(any())).thenReturn(Collections.singletonList(round));

        assertSame(offering, facade.selectTpmCourseOfferingByOfferingId(1L));
        assertEquals(1, facade.selectTpmCourseOfferingListForPortal(new TpmCourseOffering()).size());
        assertEquals(1, facade.selectTpmCourseOfferingList(new TpmCourseOffering()).size());
        assertSame(borrow, facade.submit(2L));
        facade.cancel(2L);
        Map<String, Object> trace = facade.trace(2L);
        assertEquals(0, trace.size());
        assertEquals(1, facade.checkSelectionConflicts(3L, 1L, 4L).size());
        assertSame(ok, facade.enrollWithValidation(3L, 1L, 4L));
        assertEquals(1, facade.insertTpmSelectionEnrollment(enrollment));
        assertEquals(1, facade.selectTpmSelectionEnrollmentList(new TpmSelectionEnrollment()).size());
        assertSame(enrollment, facade.selectTpmSelectionEnrollmentByEnrollId(5L));
        assertEquals(1, facade.deleteTpmSelectionEnrollmentByEnrollId(5L));
        assertEquals(1, facade.selectTpmSelectionRoundList(new TpmSelectionRound()).size());
        verify(brmBorrowFlowService).cancel(2L);
        verify(tpmSelectionEnrollmentService).checkSelectionConflicts(eq(3L), eq(1L), eq(4L));
    }
}
