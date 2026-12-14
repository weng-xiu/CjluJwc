package com.yu.brm.facade;

import java.util.Date;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.yu.brm.domain.BrmClass;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.brm.domain.BrmSemester;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.service.impl.BrmClassServiceImpl;
import com.yu.brm.service.impl.BrmClassroomBorrowServiceImpl;
import com.yu.brm.service.impl.BrmClassroomServiceImpl;
import com.yu.brm.service.impl.BrmDepartmentServiceImpl;
import com.yu.brm.service.impl.BrmSemesterServiceImpl;
import com.yu.brm.service.impl.BrmTeacherServiceImpl;
import com.yu.common.core.domain.entity.SysDept;

/**
 * 基础资源协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class BrmCollaborationFacadeImpl implements BrmCollaborationFacade
{
    @Autowired
    private BrmTeacherServiceImpl brmTeacherService;

    @Autowired
    private BrmClassroomServiceImpl brmClassroomService;

    @Autowired
    private BrmClassServiceImpl brmClassService;

    @Autowired
    private BrmSemesterServiceImpl brmSemesterService;

    @Autowired
    private BrmDepartmentServiceImpl brmDepartmentService;

    @Autowired
    private BrmClassroomBorrowServiceImpl brmClassroomBorrowService;

    @Override
    public List<BrmTeacher> selectBrmTeacherListWithoutScope(BrmTeacher brmTeacher)
    {
        return brmTeacherService.selectBrmTeacherListWithoutScope(brmTeacher);
    }

    @Override
    public BrmTeacher selectBrmTeacherByTeacherId(Long teacherId)
    {
        return brmTeacherService.selectBrmTeacherByTeacherId(teacherId);
    }

    @Override
    public BrmTeacher selectBrmTeacherByUserId(Long userId)
    {
        return brmTeacherService.selectBrmTeacherByUserId(userId);
    }

    @Override
    public int insertBrmTeacher(BrmTeacher brmTeacher)
    {
        return brmTeacherService.insertBrmTeacher(brmTeacher);
    }

    @Override
    public int updateBrmTeacher(BrmTeacher brmTeacher)
    {
        return brmTeacherService.updateBrmTeacher(brmTeacher);
    }

    @Override
    public int deleteBrmTeacherByTeacherId(Long teacherId)
    {
        return brmTeacherService.deleteBrmTeacherByTeacherId(teacherId);
    }

    @Override
    public List<BrmClassroom> selectBrmClassroomList(BrmClassroom brmClassroom)
    {
        return brmClassroomService.selectBrmClassroomList(brmClassroom);
    }

    @Override
    public BrmClassroom selectBrmClassroomByClassroomId(Long classroomId)
    {
        return brmClassroomService.selectBrmClassroomByClassroomId(classroomId);
    }

    @Override
    public List<BrmClassroom> selectClassroomsByMinCapacity(Integer minCapacity)
    {
        return brmClassroomService.selectClassroomsByMinCapacity(minCapacity);
    }

    @Override
    public BrmClass selectBrmClassByClassId(Long classId)
    {
        return brmClassService.selectBrmClassByClassId(classId);
    }

    @Override
    public List<BrmSemester> selectBrmSemesterList(BrmSemester brmSemester)
    {
        return brmSemesterService.selectBrmSemesterList(brmSemester);
    }

    @Override
    public int upsertFromSysDept(SysDept sysDept)
    {
        return brmDepartmentService.upsertFromSysDept(sysDept);
    }

    @Override
    public int deleteByDeptId(Long deptId)
    {
        return brmDepartmentService.deleteByDeptId(deptId);
    }

    @Override
    public BrmClassroomBorrow selectBrmClassroomBorrowByBorrowId(Long borrowId)
    {
        return brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(borrowId);
    }

    @Override
    public List<BrmClassroomBorrow> selectBrmClassroomBorrowList(BrmClassroomBorrow brmClassroomBorrow)
    {
        return brmClassroomBorrowService.selectBrmClassroomBorrowList(brmClassroomBorrow);
    }

    @Override
    public int insertBrmClassroomBorrow(BrmClassroomBorrow brmClassroomBorrow)
    {
        return brmClassroomBorrowService.insertBrmClassroomBorrow(brmClassroomBorrow);
    }

    @Override
    public int updateBrmClassroomBorrow(BrmClassroomBorrow brmClassroomBorrow)
    {
        return brmClassroomBorrowService.updateBrmClassroomBorrow(brmClassroomBorrow);
    }

    @Override
    public List<String> checkConflict(Long classroomId, Date borrowDate, String startTime, String endTime,
            Long excludeBorrowId)
    {
        return brmClassroomBorrowService.checkConflict(classroomId, borrowDate, startTime, endTime, excludeBorrowId);
    }

    @Override
    public Map<String, Object> classroomOccupancy(Long classroomId, Date beginDate, Date endDate)
    {
        return brmClassroomBorrowService.classroomOccupancy(classroomId, beginDate, endDate);
    }
}
