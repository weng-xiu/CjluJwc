package com.yu.tpm.facade;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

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
 * 教务域门户协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class TpmPortalFacadeImpl implements TpmPortalFacade
{
    @Autowired
    private TpmScheduleAdjustmentServiceImpl tpmScheduleAdjustmentService;

    @Autowired
    private TpmScheduleServiceImpl tpmScheduleService;

    @Autowired
    private TpmCourseOfferingServiceImpl tpmCourseOfferingService;

    @Autowired
    private BrmBorrowFlowServiceImpl brmBorrowFlowService;

    @Autowired
    private TpmSelectionEnrollmentServiceImpl tpmSelectionEnrollmentService;

    @Autowired
    private TpmSelectionRoundServiceImpl tpmSelectionRoundService;

    @Override
    public List<TpmScheduleAdjustment> selectTpmScheduleAdjustmentList(TpmScheduleAdjustment query)
    {
        return tpmScheduleAdjustmentService.selectTpmScheduleAdjustmentList(query);
    }

    @Override
    public int insertTpmScheduleAdjustment(TpmScheduleAdjustment adjustment)
    {
        return tpmScheduleAdjustmentService.insertTpmScheduleAdjustment(adjustment);
    }

    @Override
    public TpmScheduleAdjustment selectTpmScheduleAdjustmentByAdjustId(Long adjustId)
    {
        return tpmScheduleAdjustmentService.selectTpmScheduleAdjustmentByAdjustId(adjustId);
    }

    @Override
    public int cancelByApplicant(Long adjustId, String operator)
    {
        return tpmScheduleAdjustmentService.cancelByApplicant(adjustId, operator);
    }

    @Override
    public void approve(Long adjustId, String approveComment)
    {
        tpmScheduleAdjustmentService.approve(adjustId, approveComment);
    }

    @Override
    public void reject(Long adjustId, String approveComment)
    {
        tpmScheduleAdjustmentService.reject(adjustId, approveComment);
    }

    @Override
    public List<TpmSchedule> selectTpmScheduleList(TpmSchedule query)
    {
        return tpmScheduleService.selectTpmScheduleList(query);
    }

    @Override
    public TpmSchedule selectTpmScheduleByScheduleId(Long scheduleId)
    {
        return tpmScheduleService.selectTpmScheduleByScheduleId(scheduleId);
    }

    @Override
    public List<TpmSchedule> selectStudentScheduleList(Long studentId, Long semesterId)
    {
        return tpmScheduleService.selectStudentScheduleList(studentId, semesterId);
    }

    @Override
    public TpmCourseOffering selectTpmCourseOfferingByOfferingId(Long offeringId)
    {
        return tpmCourseOfferingService.selectTpmCourseOfferingByOfferingId(offeringId);
    }

    @Override
    public List<TpmCourseOffering> selectTpmCourseOfferingListForPortal(TpmCourseOffering query)
    {
        return tpmCourseOfferingService.selectTpmCourseOfferingListForPortal(query);
    }

    @Override
    public List<TpmCourseOffering> selectTpmCourseOfferingList(TpmCourseOffering query)
    {
        return tpmCourseOfferingService.selectTpmCourseOfferingList(query);
    }

    @Override
    public BrmClassroomBorrow submit(Long borrowId)
    {
        return brmBorrowFlowService.submit(borrowId);
    }

    @Override
    public void cancel(Long borrowId)
    {
        brmBorrowFlowService.cancel(borrowId);
    }

    @Override
    public Map<String, Object> trace(Long borrowId)
    {
        return brmBorrowFlowService.trace(borrowId);
    }

    @Override
    public List<ConflictWarning> checkSelectionConflicts(Long studentId, Long courseOfferingId, Long roundId)
    {
        return tpmSelectionEnrollmentService.checkSelectionConflicts(studentId, courseOfferingId, roundId);
    }

    @Override
    public AjaxResult enrollWithValidation(Long studentId, Long courseOfferingId, Long roundId)
    {
        return tpmSelectionEnrollmentService.enrollWithValidation(studentId, courseOfferingId, roundId);
    }

    @Override
    public int insertTpmSelectionEnrollment(TpmSelectionEnrollment enrollment)
    {
        return tpmSelectionEnrollmentService.insertTpmSelectionEnrollment(enrollment);
    }

    @Override
    public List<TpmSelectionEnrollment> selectTpmSelectionEnrollmentList(TpmSelectionEnrollment query)
    {
        return tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentList(query);
    }

    @Override
    public TpmSelectionEnrollment selectTpmSelectionEnrollmentByEnrollId(Long enrollId)
    {
        return tpmSelectionEnrollmentService.selectTpmSelectionEnrollmentByEnrollId(enrollId);
    }

    @Override
    public int deleteTpmSelectionEnrollmentByEnrollId(Long enrollId)
    {
        return tpmSelectionEnrollmentService.deleteTpmSelectionEnrollmentByEnrollId(enrollId);
    }

    @Override
    public List<TpmSelectionRound> selectTpmSelectionRoundList(TpmSelectionRound query)
    {
        return tpmSelectionRoundService.selectTpmSelectionRoundList(query);
    }
}
