package com.yu.brm.facade;

import java.util.Date;
import java.util.List;
import java.util.Map;

import com.yu.brm.domain.BrmClass;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.brm.domain.BrmSemester;
import com.yu.brm.domain.BrmTeacher;
import com.yu.common.core.domain.entity.SysDept;

/**
 * 基础资源协作门面（A-2）。
 *
 * <p>其他业务模块（考试、排课、选课、门户、账号同步等）只能通过本门面读取基础资源数据，
 * 不再直接依赖 {@code com.yu.brm.service.impl} 下的具体服务实现。门面只暴露跨模块真正使用的方法，
 * 后续如需把 brm 拆成独立进程，可在这里替换为远程实现而不改调用方。</p>
 *
 * @author cjlu
 */
public interface BrmCollaborationFacade
{
    /**
     * 按条件查询教师（不套用数据权限）。
     *
     * @param brmTeacher 查询条件
     * @return 教师列表
     */
    List<BrmTeacher> selectBrmTeacherListWithoutScope(BrmTeacher brmTeacher);

    /**
     * 按教师 ID 查询教师。
     *
     * @param teacherId 教师 ID
     * @return 教师
     */
    BrmTeacher selectBrmTeacherByTeacherId(Long teacherId);

    /**
     * 按用户 ID 查询教师。
     *
     * @param userId 用户 ID
     * @return 教师
     */
    BrmTeacher selectBrmTeacherByUserId(Long userId);

    /**
     * 新增教师档案（账号同步使用）。
     *
     * @param brmTeacher 教师
     * @return 影响行数
     */
    int insertBrmTeacher(BrmTeacher brmTeacher);

    /**
     * 修改教师档案（账号同步使用）。
     *
     * @param brmTeacher 教师
     * @return 影响行数
     */
    int updateBrmTeacher(BrmTeacher brmTeacher);

    /**
     * 按教师 ID 删除教师档案（账号清理使用）。
     *
     * @param teacherId 教师 ID
     * @return 影响行数
     */
    int deleteBrmTeacherByTeacherId(Long teacherId);

    /**
     * 按条件查询教室。
     *
     * @param brmClassroom 查询条件
     * @return 教室列表
     */
    List<BrmClassroom> selectBrmClassroomList(BrmClassroom brmClassroom);

    /**
     * 按教室 ID 查询教室。
     *
     * @param classroomId 教室 ID
     * @return 教室
     */
    BrmClassroom selectBrmClassroomByClassroomId(Long classroomId);

    /**
     * 查询容量不小于指定值的教室。
     *
     * @param minCapacity 最小容量
     * @return 教室列表
     */
    List<BrmClassroom> selectClassroomsByMinCapacity(Integer minCapacity);

    /**
     * 按班级 ID 查询班级。
     *
     * @param classId 班级 ID
     * @return 班级
     */
    BrmClass selectBrmClassByClassId(Long classId);

    /**
     * 按条件查询学期。
     *
     * @param brmSemester 查询条件
     * @return 学期列表
     */
    List<BrmSemester> selectBrmSemesterList(BrmSemester brmSemester);

    /**
     * 由系统部门同步/更新院系。
     *
     * @param sysDept 系统部门
     * @return 影响行数
     */
    int upsertFromSysDept(SysDept sysDept);

    /**
     * 按部门 ID 删除院系。
     *
     * @param deptId 部门 ID
     * @return 影响行数
     */
    int deleteByDeptId(Long deptId);

    /**
     * 按借用 ID 查询教室借用单。
     *
     * @param borrowId 借用 ID
     * @return 借用单
     */
    BrmClassroomBorrow selectBrmClassroomBorrowByBorrowId(Long borrowId);

    /**
     * 按条件查询教室借用单。
     *
     * @param brmClassroomBorrow 查询条件
     * @return 借用单列表
     */
    List<BrmClassroomBorrow> selectBrmClassroomBorrowList(BrmClassroomBorrow brmClassroomBorrow);

    /**
     * 新增教室借用单。
     *
     * @param brmClassroomBorrow 借用单
     * @return 影响行数
     */
    int insertBrmClassroomBorrow(BrmClassroomBorrow brmClassroomBorrow);

    /**
     * 修改教室借用单。
     *
     * @param brmClassroomBorrow 借用单
     * @return 影响行数
     */
    int updateBrmClassroomBorrow(BrmClassroomBorrow brmClassroomBorrow);

    /**
     * 检查教室在指定时段是否冲突。
     *
     * @param classroomId     教室 ID
     * @param borrowDate      借用日期
     * @param startTime       开始时间
     * @param endTime         结束时间
     * @param excludeBorrowId 需排除的借用单 ID
     * @return 冲突提示列表，空表示无冲突
     */
    List<String> checkConflict(Long classroomId, Date borrowDate, String startTime, String endTime, Long excludeBorrowId);

    /**
     * 查询教室占用情况。
     *
     * @param classroomId 教室 ID
     * @param beginDate   起始日期
     * @param endDate     结束日期
     * @return 占用情况
     */
    Map<String, Object> classroomOccupancy(Long classroomId, Date beginDate, Date endDate);
}
