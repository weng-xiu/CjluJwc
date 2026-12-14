package com.yu.brm.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Date;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
 * A-2 基础资源协作门面：只验证「逐方法原样委托」，业务语义由各服务自身测试覆盖。
 *
 * @author cjlu
 */
@ExtendWith(MockitoExtension.class)
class BrmCollaborationFacadeImplTest
{
    @Mock
    private BrmTeacherServiceImpl brmTeacherService;

    @Mock
    private BrmClassroomServiceImpl brmClassroomService;

    @Mock
    private BrmClassServiceImpl brmClassService;

    @Mock
    private BrmSemesterServiceImpl brmSemesterService;

    @Mock
    private BrmDepartmentServiceImpl brmDepartmentService;

    @Mock
    private BrmClassroomBorrowServiceImpl brmClassroomBorrowService;

    @InjectMocks
    private BrmCollaborationFacadeImpl facade;

    @Test
    @DisplayName("教师查询与档案写入原样委托")
    void teacherMethods_delegate()
    {
        BrmTeacher teacher = new BrmTeacher();
        when(brmTeacherService.selectBrmTeacherListWithoutScope(any())).thenReturn(Collections.singletonList(teacher));
        when(brmTeacherService.selectBrmTeacherByTeacherId(1L)).thenReturn(teacher);
        when(brmTeacherService.selectBrmTeacherByUserId(2L)).thenReturn(teacher);
        when(brmTeacherService.insertBrmTeacher(teacher)).thenReturn(1);
        when(brmTeacherService.updateBrmTeacher(teacher)).thenReturn(1);
        when(brmTeacherService.deleteBrmTeacherByTeacherId(1L)).thenReturn(1);

        assertEquals(1, facade.selectBrmTeacherListWithoutScope(new BrmTeacher()).size());
        assertSame(teacher, facade.selectBrmTeacherByTeacherId(1L));
        assertSame(teacher, facade.selectBrmTeacherByUserId(2L));
        assertEquals(1, facade.insertBrmTeacher(teacher));
        assertEquals(1, facade.updateBrmTeacher(teacher));
        assertEquals(1, facade.deleteBrmTeacherByTeacherId(1L));
    }

    @Test
    @DisplayName("教室、班级、学期查询原样委托")
    void resourceMethods_delegate()
    {
        BrmClassroom classroom = new BrmClassroom();
        BrmClass clazz = new BrmClass();
        BrmSemester semester = new BrmSemester();
        when(brmClassroomService.selectBrmClassroomList(any())).thenReturn(Collections.singletonList(classroom));
        when(brmClassroomService.selectBrmClassroomByClassroomId(1L)).thenReturn(classroom);
        when(brmClassroomService.selectClassroomsByMinCapacity(60)).thenReturn(Collections.singletonList(classroom));
        when(brmClassService.selectBrmClassByClassId(2L)).thenReturn(clazz);
        when(brmSemesterService.selectBrmSemesterList(any())).thenReturn(Collections.singletonList(semester));

        assertEquals(1, facade.selectBrmClassroomList(new BrmClassroom()).size());
        assertSame(classroom, facade.selectBrmClassroomByClassroomId(1L));
        assertEquals(1, facade.selectClassroomsByMinCapacity(60).size());
        assertSame(clazz, facade.selectBrmClassByClassId(2L));
        assertEquals(1, facade.selectBrmSemesterList(new BrmSemester()).size());
    }

    @Test
    @DisplayName("院系同步与教室借用原样委托")
    void departmentAndBorrowMethods_delegate()
    {
        SysDept dept = new SysDept();
        BrmClassroomBorrow borrow = new BrmClassroomBorrow();
        Date date = new Date();
        Map<String, Object> occupancy = Collections.emptyMap();
        when(brmDepartmentService.upsertFromSysDept(dept)).thenReturn(1);
        when(brmDepartmentService.deleteByDeptId(3L)).thenReturn(1);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowByBorrowId(4L)).thenReturn(borrow);
        when(brmClassroomBorrowService.selectBrmClassroomBorrowList(any())).thenReturn(Collections.singletonList(borrow));
        when(brmClassroomBorrowService.insertBrmClassroomBorrow(borrow)).thenReturn(1);
        when(brmClassroomBorrowService.updateBrmClassroomBorrow(borrow)).thenReturn(1);
        when(brmClassroomBorrowService.checkConflict(eq(5L), any(), eq("08:00"), eq("10:00"), eq(4L)))
                .thenReturn(Collections.singletonList("冲突"));
        when(brmClassroomBorrowService.classroomOccupancy(eq(5L), any(), any())).thenReturn(occupancy);

        assertEquals(1, facade.upsertFromSysDept(dept));
        assertEquals(1, facade.deleteByDeptId(3L));
        assertSame(borrow, facade.selectBrmClassroomBorrowByBorrowId(4L));
        assertEquals(1, facade.selectBrmClassroomBorrowList(new BrmClassroomBorrow()).size());
        assertEquals(1, facade.insertBrmClassroomBorrow(borrow));
        assertEquals(1, facade.updateBrmClassroomBorrow(borrow));
        assertEquals(1, facade.checkConflict(5L, date, "08:00", "10:00", 4L).size());
        assertSame(occupancy, facade.classroomOccupancy(5L, date, date));
        verify(brmClassroomBorrowService).classroomOccupancy(5L, date, date);
    }
}
