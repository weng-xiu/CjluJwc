package com.yu.brm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import com.yu.brm.controller.dto.BrmDepartmentForm;
import com.yu.brm.controller.dto.BrmTeacherForm;
import com.yu.brm.domain.BrmAcademicYear;
import com.yu.brm.domain.BrmBuilding;
import com.yu.brm.domain.BrmCampus;
import com.yu.brm.domain.BrmClass;
import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.domain.BrmClassroomBorrow;
import com.yu.brm.domain.BrmClassroomType;
import com.yu.brm.domain.BrmDepartment;
import com.yu.brm.domain.BrmEquipment;
import com.yu.brm.domain.BrmEquipmentMaintenance;
import com.yu.brm.domain.BrmMajor;
import com.yu.brm.domain.BrmSemester;
import com.yu.brm.domain.BrmTeacher;
import com.yu.brm.domain.BrmTeacherPosition;
import com.yu.brm.domain.BrmTeacherQualification;
import com.yu.brm.service.impl.BrmAcademicYearServiceImpl;
import com.yu.brm.service.impl.BrmBuildingServiceImpl;
import com.yu.brm.service.impl.BrmCampusServiceImpl;
import com.yu.brm.service.impl.BrmClassroomBorrowServiceImpl;
import com.yu.brm.service.impl.BrmClassroomServiceImpl;
import com.yu.brm.service.impl.BrmClassroomTypeServiceImpl;
import com.yu.brm.service.impl.BrmClassServiceImpl;
import com.yu.brm.service.impl.BrmDepartmentServiceImpl;
import com.yu.brm.service.impl.BrmEquipmentMaintenanceServiceImpl;
import com.yu.brm.service.impl.BrmEquipmentServiceImpl;
import com.yu.brm.service.impl.BrmMajorServiceImpl;
import com.yu.brm.service.impl.BrmSemesterServiceImpl;
import com.yu.brm.service.impl.BrmTeacherPositionServiceImpl;
import com.yu.brm.service.impl.BrmTeacherQualificationServiceImpl;
import com.yu.brm.service.impl.BrmTeacherServiceImpl;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.utils.poi.ExcelUtil;

/**
 * 基础资源控制器 Excel 导出/模板/导入端点与子表/院系校验分支测试。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@SuppressWarnings({ "rawtypes", "unchecked" })
class BrmControllerExcelEndpointsTest
{
    @Mock
    private BrmTeacherServiceImpl brmTeacherService;
    @Mock
    private BrmClassroomServiceImpl brmClassroomService;
    @Mock
    private BrmDepartmentServiceImpl brmDepartmentService;
    @Mock
    private BrmCampusServiceImpl brmCampusService;
    @Mock
    private BrmBuildingServiceImpl brmBuildingService;
    @Mock
    private BrmClassServiceImpl brmClassService;
    @Mock
    private BrmClassroomTypeServiceImpl brmClassroomTypeService;
    @Mock
    private BrmEquipmentServiceImpl brmEquipmentService;
    @Mock
    private BrmEquipmentMaintenanceServiceImpl brmEquipmentMaintenanceService;
    @Mock
    private BrmMajorServiceImpl brmMajorService;
    @Mock
    private BrmSemesterServiceImpl brmSemesterService;
    @Mock
    private BrmAcademicYearServiceImpl brmAcademicYearService;
    @Mock
    private BrmTeacherPositionServiceImpl brmTeacherPositionService;
    @Mock
    private BrmTeacherQualificationServiceImpl brmTeacherQualificationService;
    @Mock
    private BrmClassroomBorrowServiceImpl brmClassroomBorrowService;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    private <T> T controller(Class<T> type, String field, Object service)
    {
        try
        {
            T ctrl = type.getDeclaredConstructor().newInstance();
            ReflectionTestUtils.setField(ctrl, field, service);
            return ctrl;
        }
        catch (Exception e)
        {
            throw new IllegalStateException(e);
        }
    }

    private void loginAdmin()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @Test
    @DisplayName("15 个控制器的 export 端点均构造 ExcelUtil 并委托服务查数")
    void allExportEndpointsConstructExcelUtil()
    {
        MockHttpServletResponse resp = new MockHttpServletResponse();
        when(brmTeacherService.selectBrmTeacherList(any())).thenReturn(new ArrayList<>());
        when(brmClassroomService.selectBrmClassroomList(any())).thenReturn(new ArrayList<>());
        when(brmDepartmentService.selectBrmDepartmentList(any())).thenReturn(new ArrayList<>());
        when(brmCampusService.selectBrmCampusList(any())).thenReturn(new ArrayList<>());
        when(brmBuildingService.selectBrmBuildingList(any())).thenReturn(new ArrayList<>());
        when(brmClassService.selectBrmClassList(any())).thenReturn(new ArrayList<>());
        when(brmClassroomTypeService.selectBrmClassroomTypeList(any())).thenReturn(new ArrayList<>());
        when(brmEquipmentService.selectBrmEquipmentList(any())).thenReturn(new ArrayList<>());
        when(brmEquipmentMaintenanceService.selectBrmEquipmentMaintenanceList(any())).thenReturn(new ArrayList<>());
        when(brmMajorService.selectBrmMajorList(any())).thenReturn(new ArrayList<>());
        when(brmSemesterService.selectBrmSemesterList(any())).thenReturn(new ArrayList<>());
        when(brmAcademicYearService.selectBrmAcademicYearList(any())).thenReturn(new ArrayList<>());
        when(brmTeacherPositionService.selectBrmTeacherPositionList(any())).thenReturn(new ArrayList<>());
        when(brmTeacherQualificationService.selectBrmTeacherQualificationList(any())).thenReturn(new ArrayList<>());
        when(brmClassroomBorrowService.selectBrmClassroomBorrowList(any())).thenReturn(new ArrayList<>());

        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            controller(BrmTeacherController.class, "brmTeacherService", brmTeacherService)
                    .export(resp, new BrmTeacher());
            controller(BrmClassroomController.class, "brmClassroomService", brmClassroomService)
                    .export(resp, new BrmClassroom());
            controller(BrmDepartmentController.class, "brmDepartmentService", brmDepartmentService)
                    .export(resp, new BrmDepartment());
            controller(BrmCampusController.class, "brmCampusService", brmCampusService)
                    .export(resp, new BrmCampus());
            controller(BrmBuildingController.class, "brmBuildingService", brmBuildingService)
                    .export(resp, new BrmBuilding());
            controller(BrmClassController.class, "brmClassService", brmClassService)
                    .export(resp, new BrmClass());
            controller(BrmClassroomTypeController.class, "brmClassroomTypeService", brmClassroomTypeService)
                    .export(resp, new BrmClassroomType());
            controller(BrmEquipmentController.class, "brmEquipmentService", brmEquipmentService)
                    .export(resp, new BrmEquipment());
            controller(BrmEquipmentMaintenanceController.class, "brmEquipmentMaintenanceService",
                    brmEquipmentMaintenanceService).export(resp, new BrmEquipmentMaintenance());
            controller(BrmMajorController.class, "brmMajorService", brmMajorService)
                    .export(resp, new BrmMajor());
            controller(BrmSemesterController.class, "brmSemesterService", brmSemesterService)
                    .export(resp, new BrmSemester());
            controller(BrmAcademicYearController.class, "brmAcademicYearService", brmAcademicYearService)
                    .export(resp, new BrmAcademicYear());
            controller(BrmTeacherPositionController.class, "brmTeacherPositionService", brmTeacherPositionService)
                    .export(resp, new BrmTeacherPosition());
            controller(BrmTeacherQualificationController.class, "brmTeacherQualificationService",
                    brmTeacherQualificationService).export(resp, new BrmTeacherQualification());
            controller(BrmClassroomBorrowController.class, "brmClassroomBorrowService", brmClassroomBorrowService)
                    .export(resp, new BrmClassroomBorrow());

            assertEquals(15, construction.constructed().size());
        }
    }

    @Test
    @DisplayName("教师/教室模板下载与 Excel 导入走真实端点逻辑并回传导入结果")
    void teacherAndClassroomImportEndpoints() throws Exception
    {
        loginAdmin();
        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class, (mock, ctx) -> {
            when(mock.importExcel(any(InputStream.class))).thenReturn(new ArrayList<>());
        }))
        {
            BrmTeacherController teacherCtrl = controller(BrmTeacherController.class, "brmTeacherService",
                    brmTeacherService);
            MockHttpServletResponse resp = new MockHttpServletResponse();
            teacherCtrl.importTemplate(resp);
            assertEquals(1, construction.constructed().size());

            MultipartFile teacherFile = mock(MultipartFile.class);
            when(teacherFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
            when(brmTeacherService.importTeacher(anyList(), eq("admin"), eq(true))).thenReturn("教师导入完成");
            AjaxResult teacherResult = teacherCtrl.importData(teacherFile, true);
            assertEquals("教师导入完成", teacherResult.get(AjaxResult.MSG_TAG));
            verify(brmTeacherService).importTeacher(anyList(), eq("admin"), eq(true));

            BrmClassroomController classroomCtrl = controller(BrmClassroomController.class, "brmClassroomService",
                    brmClassroomService);
            classroomCtrl.importTemplate(resp);
            assertEquals(3, construction.constructed().size());

            MultipartFile classroomFile = mock(MultipartFile.class);
            when(classroomFile.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[] { 1 }));
            when(brmClassroomService.importClassroom(anyList(), eq("admin"), eq(false))).thenReturn("教室导入完成");
            AjaxResult classroomResult = classroomCtrl.importData(classroomFile, false);
            assertEquals("教室导入完成", classroomResult.get(AjaxResult.MSG_TAG));
            verify(brmClassroomService).importClassroom(anyList(), eq("admin"), eq(false));
        }
    }

    @Test
    @DisplayName("教师新增：主表属性拷贝并把任职/资格子表逐项映射为实体")
    void teacherAddMapsSublistItems()
    {
        BrmTeacherController ctrl = controller(BrmTeacherController.class, "brmTeacherService", brmTeacherService);
        BrmTeacherForm form = new BrmTeacherForm();
        form.setTeacherCode("T001");
        form.setTeacherName("张三");
        form.setDeptId(3L);
        BrmTeacherForm.PositionItem pos = new BrmTeacherForm.PositionItem();
        pos.setPosId(1L);
        pos.setDeptId(2L);
        pos.setPositionTitle("讲师");
        pos.setIsCurrent("1");
        BrmTeacherForm.QualificationItem qual = new BrmTeacherForm.QualificationItem();
        qual.setQualId(5L);
        qual.setCourseCategory("数学");
        qual.setStatus("0");
        form.setPositionList(List.of(pos));
        form.setQualificationList(List.of(qual));
        when(brmTeacherService.insertBrmTeacher(any(BrmTeacher.class))).thenReturn(1);

        AjaxResult result = ctrl.add(form);

        assertTrue(result.isSuccess());
        ArgumentCaptor<BrmTeacher> captor = ArgumentCaptor.forClass(BrmTeacher.class);
        verify(brmTeacherService).insertBrmTeacher(captor.capture());
        BrmTeacher entity = captor.getValue();
        assertEquals("T001", entity.getTeacherCode());
        assertEquals("张三", entity.getTeacherName());
        assertEquals(3L, entity.getDeptId());
        assertEquals(1, entity.getPositionList().size());
        BrmTeacherPosition mappedPos = entity.getPositionList().get(0);
        assertEquals(1L, mappedPos.getPosId());
        assertEquals(2L, mappedPos.getDeptId());
        assertEquals("讲师", mappedPos.getPositionTitle());
        assertEquals("1", mappedPos.getIsCurrent());
        assertEquals(1, entity.getQualificationList().size());
        BrmTeacherQualification mappedQual = entity.getQualificationList().get(0);
        assertEquals(5L, mappedQual.getQualId());
        assertEquals("数学", mappedQual.getCourseCategory());
        assertEquals("0", mappedQual.getStatus());
    }

    @Test
    @DisplayName("院系编辑与删除：名称重复/上级是自己/存在教师等分支返回明确错误")
    void departmentEditAndRemoveBranches()
    {
        BrmDepartmentController ctrl = controller(BrmDepartmentController.class, "brmDepartmentService",
                brmDepartmentService);

        BrmDepartmentForm duplicate = new BrmDepartmentForm();
        duplicate.setDeptId(9L);
        duplicate.setParentId(1L);
        duplicate.setDeptName("重复院系");
        when(brmDepartmentService.checkDeptNameUnique(any(BrmDepartment.class))).thenReturn("0");
        AjaxResult dupRes = ctrl.edit(duplicate);
        assertFalse(dupRes.isSuccess());
        assertTrue(String.valueOf(dupRes.get(AjaxResult.MSG_TAG)).contains("院系名称已存在"));

        BrmDepartmentForm selfParent = new BrmDepartmentForm();
        selfParent.setDeptId(9L);
        selfParent.setParentId(9L);
        selfParent.setDeptName("自身院系");
        when(brmDepartmentService.checkDeptNameUnique(any(BrmDepartment.class))).thenReturn("1");
        AjaxResult selfRes = ctrl.edit(selfParent);
        assertFalse(selfRes.isSuccess());
        assertTrue(String.valueOf(selfRes.get(AjaxResult.MSG_TAG)).contains("上级院系不能是自己"));

        BrmDepartmentForm withChildren = new BrmDepartmentForm();
        withChildren.setDeptId(10L);
        withChildren.setParentId(1L);
        withChildren.setDeptName("有子院系");
        withChildren.setStatus("1");
        when(brmDepartmentService.selectChildrenDeptById(10L)).thenReturn(List.of(new BrmDepartment()));
        AjaxResult childRes = ctrl.edit(withChildren);
        assertFalse(childRes.isSuccess());
        assertTrue(String.valueOf(childRes.get(AjaxResult.MSG_TAG)).contains("包含未停用的子院系"));

        AjaxResult rootDelete = ctrl.remove(new Long[] { 100L });
        assertTrue(String.valueOf(rootDelete.get(AjaxResult.MSG_TAG)).contains("根节点不能删除"));

        when(brmDepartmentService.selectChildrenDeptById(20L)).thenReturn(new ArrayList<>());
        when(brmDepartmentService.checkDeptExistUser(20L)).thenReturn(true);
        AjaxResult userDelete = ctrl.remove(new Long[] { 20L });
        assertTrue(String.valueOf(userDelete.get(AjaxResult.MSG_TAG)).contains("院系存在教师"));
    }
}
