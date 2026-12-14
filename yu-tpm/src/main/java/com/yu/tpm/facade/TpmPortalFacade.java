package com.yu.tpm.facade;

import java.util.List;
import java.util.Map;

import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.tpm.domain.TpmCourseOffering;
import com.yu.tpm.domain.TpmSchedule;
import com.yu.tpm.domain.TpmScheduleAdjustment;
import com.yu.tpm.domain.TpmSelectionEnrollment;
import com.yu.tpm.domain.TpmSelectionRound;
import com.yu.tpm.domain.dto.ConflictWarning;

/**
 * 教务域门户协作门面（A-2）。
 *
 * <p>门户只通过本门面读取课表、选课、调停课与教室借用流程能力，不再直接依赖
 * {@code com.yu.tpm.service.impl} 下的具体实现。门面只暴露门户实际使用的方法。</p>
 *
 * @author cjlu
 */
public interface TpmPortalFacade
{
    /**
     * 查询调停课申请列表。
     *
     * @param query 查询条件
     * @return 申请列表
     */
    List<TpmScheduleAdjustment> selectTpmScheduleAdjustmentList(TpmScheduleAdjustment query);

    /**
     * 新增调停课申请。
     *
     * @param adjustment 申请
     * @return 影响行数
     */
    int insertTpmScheduleAdjustment(TpmScheduleAdjustment adjustment);

    /**
     * 按 ID 查询调停课申请。
     *
     * @param adjustId 申请 ID
     * @return 申请
     */
    TpmScheduleAdjustment selectTpmScheduleAdjustmentByAdjustId(Long adjustId);

    /**
     * 申请人撤销调停课申请。
     *
     * @param adjustId 申请 ID
     * @param operator 操作人
     * @return 影响行数
     */
    int cancelByApplicant(Long adjustId, String operator);

    /**
     * 审批通过调停课申请。
     *
     * @param adjustId       申请 ID
     * @param approveComment 审批意见
     */
    void approve(Long adjustId, String approveComment);

    /**
     * 驳回调停课申请。
     *
     * @param adjustId       申请 ID
     * @param approveComment 审批意见
     */
    void reject(Long adjustId, String approveComment);

    /**
     * 查询课表列表。
     *
     * @param query 查询条件
     * @return 课表列表
     */
    List<TpmSchedule> selectTpmScheduleList(TpmSchedule query);

    /**
     * 按 ID 查询课表。
     *
     * @param scheduleId 课表 ID
     * @return 课表
     */
    TpmSchedule selectTpmScheduleByScheduleId(Long scheduleId);

    /**
     * 查询学生课表。
     *
     * @param studentId  学生 ID
     * @param semesterId 学期 ID
     * @return 课表列表
     */
    List<TpmSchedule> selectStudentScheduleList(Long studentId, Long semesterId);

    /**
     * 按 ID 查询开课。
     *
     * @param offeringId 开课 ID
     * @return 开课
     */
    TpmCourseOffering selectTpmCourseOfferingByOfferingId(Long offeringId);

    /**
     * 查询门户开课列表。
     *
     * @param query 查询条件
     * @return 开课列表
     */
    List<TpmCourseOffering> selectTpmCourseOfferingListForPortal(TpmCourseOffering query);

    /**
     * 查询开课列表。
     *
     * @param query 查询条件
     * @return 开课列表
     */
    List<TpmCourseOffering> selectTpmCourseOfferingList(TpmCourseOffering query);

    /**
     * 提交教室借用申请。
     *
     * @param borrowId 借用 ID
     * @return 借用单
     */
    BrmClassroomBorrow submit(Long borrowId);

    /**
     * 撤销教室借用申请。
     *
     * @param borrowId 借用 ID
     */
    void cancel(Long borrowId);

    /**
     * 查询借用流程轨迹。
     *
     * @param borrowId 借用 ID
     * @return 轨迹
     */
    Map<String, Object> trace(Long borrowId);

    /**
     * 选课冲突预检。
     *
     * @param studentId        学生 ID
     * @param courseOfferingId 开课 ID
     * @param roundId          轮次 ID
     * @return 冲突提示
     */
    List<ConflictWarning> checkSelectionConflicts(Long studentId, Long courseOfferingId, Long roundId);

    /**
     * 带校验的选课。
     *
     * @param studentId        学生 ID
     * @param courseOfferingId 开课 ID
     * @param roundId          轮次 ID
     * @return 选课结果
     */
    AjaxResult enrollWithValidation(Long studentId, Long courseOfferingId, Long roundId);

    /**
     * 新增选课记录。
     *
     * @param enrollment 选课记录
     * @return 影响行数
     */
    int insertTpmSelectionEnrollment(TpmSelectionEnrollment enrollment);

    /**
     * 查询选课记录列表。
     *
     * @param query 查询条件
     * @return 选课记录列表
     */
    List<TpmSelectionEnrollment> selectTpmSelectionEnrollmentList(TpmSelectionEnrollment query);

    /**
     * 按 ID 查询选课记录。
     *
     * @param enrollId 选课记录 ID
     * @return 选课记录
     */
    TpmSelectionEnrollment selectTpmSelectionEnrollmentByEnrollId(Long enrollId);

    /**
     * 按 ID 删除选课记录。
     *
     * @param enrollId 选课记录 ID
     * @return 影响行数
     */
    int deleteTpmSelectionEnrollmentByEnrollId(Long enrollId);

    /**
     * 查询选课轮次列表。
     *
     * @param query 查询条件
     * @return 轮次列表
     */
    List<TpmSelectionRound> selectTpmSelectionRoundList(TpmSelectionRound query);
}
