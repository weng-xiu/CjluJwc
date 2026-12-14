package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmClassroom;
import com.yu.brm.domain.BrmClassroomType;
import com.yu.brm.domain.BrmBuilding;
import com.yu.brm.mapper.BrmBuildingMapper;
import com.yu.brm.mapper.BrmClassroomMapper;
import com.yu.brm.mapper.BrmClassroomTypeMapper;
import com.yu.common.exception.ServiceException;

/**
 * 教室服务测试（G5 覆盖率爬坡 · V6.25 · yu-brm）。
 *
 * <p>锁定真实业务规则：写操作的容量正整数校验、P7 批量导入的逐行校验
 * （名称/教学楼/类型必填、容量为正、教学楼与类型外键存在、教学楼+名称业务唯一、
 * updateSupport 开关、部分失败不回滚、写库异常逐行捕获）。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmClassroomServiceImplTest
{
    @Mock
    private BrmClassroomMapper brmClassroomMapper;

    @Mock
    private BrmBuildingMapper brmBuildingMapper;

    @Mock
    private BrmClassroomTypeMapper brmClassroomTypeMapper;

    @InjectMocks
    private BrmClassroomServiceImpl classroomService;

    private BrmClassroom room(Long id)
    {
        BrmClassroom c = new BrmClassroom();
        c.setClassroomId(id);
        return c;
    }

    private BrmClassroom importRow(String name, Long buildingId, Long typeId, Integer capacity)
    {
        BrmClassroom c = new BrmClassroom();
        c.setClassroomName(name);
        c.setBuildingId(buildingId);
        c.setTypeId(typeId);
        c.setCapacity(capacity);
        return c;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmClassroom one = room(1L);
        when(brmClassroomMapper.selectBrmClassroomByClassroomId(1L)).thenReturn(one);
        when(brmClassroomMapper.selectBrmClassroomList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, classroomService.selectBrmClassroomByClassroomId(1L));
        assertEquals(1, classroomService.selectBrmClassroomList(new BrmClassroom()).size());
    }

    @Test
    @DisplayName("A-2 门面：按最小容量查询教室，null 按 0 处理")
    void selectClassroomsByMinCapacity_delegates()
    {
        BrmClassroom one = room(1L);
        when(brmClassroomMapper.selectByMinCapacity(60)).thenReturn(Collections.singletonList(one));
        when(brmClassroomMapper.selectByMinCapacity(0)).thenReturn(Collections.emptyList());

        assertEquals(1, classroomService.selectClassroomsByMinCapacity(60).size());
        assertTrue(classroomService.selectClassroomsByMinCapacity(null).isEmpty());
        verify(brmClassroomMapper).selectByMinCapacity(0);
    }

    @Test
    @DisplayName("新增：容量为正或为空时放行，补创建时间")
    void insert_validCapacity_succeeds()
    {
        BrmClassroom c = room(null);
        c.setCapacity(60);
        when(brmClassroomMapper.insertBrmClassroom(c)).thenReturn(1);
        assertEquals(1, classroomService.insertBrmClassroom(c));
        assertTrue(c.getCreateTime() != null);

        BrmClassroom noCap = room(null);
        when(brmClassroomMapper.insertBrmClassroom(noCap)).thenReturn(1);
        assertEquals(1, classroomService.insertBrmClassroom(noCap));
    }

    @Test
    @DisplayName("新增：容量 <= 0 抛业务异常且不插入")
    void insert_nonPositiveCapacity_throws()
    {
        BrmClassroom c = room(null);
        c.setCapacity(0);
        assertThrows(ServiceException.class, () -> classroomService.insertBrmClassroom(c));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());

        c.setCapacity(-5);
        assertThrows(ServiceException.class, () -> classroomService.insertBrmClassroom(c));
    }

    @Test
    @DisplayName("修改：容量为正放行并补更新时间；容量非法抛异常不更新")
    void update_capacityGuarded()
    {
        BrmClassroom c = room(1L);
        c.setCapacity(40);
        when(brmClassroomMapper.updateBrmClassroom(c)).thenReturn(1);
        assertEquals(1, classroomService.updateBrmClassroom(c));
        assertTrue(c.getUpdateTime() != null);

        BrmClassroom bad = room(2L);
        bad.setCapacity(-1);
        assertThrows(ServiceException.class, () -> classroomService.updateBrmClassroom(bad));
        verify(brmClassroomMapper, never()).updateBrmClassroom(bad);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmClassroomMapper.deleteBrmClassroomByClassroomId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmClassroomMapper.deleteBrmClassroomByClassroomIds(ids)).thenReturn(2);

        assertEquals(1, classroomService.deleteBrmClassroomByClassroomId(1L));
        assertEquals(2, classroomService.deleteBrmClassroomByClassroomIds(ids));
    }

    // ---------- P7 批量导入 importClassroom ----------

    @Test
    @DisplayName("导入：入参为 null 或空列表直接抛业务异常")
    void import_emptyInput_throws()
    {
        assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(null, "admin", false));
        assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.emptyList(), "admin", false));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教室名称为空记失败，不查外键不写库")
    void import_blankName_fails()
    {
        BrmClassroom row = importRow(" ", 10L, 20L, 50);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教室名称不能为空"));
        verify(brmBuildingMapper, never()).selectBrmBuildingByBuildingId(anyLong());
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教学楼 ID 为空记失败")
    void import_nullBuilding_fails()
    {
        BrmClassroom row = importRow("A101", null, 20L, 50);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教学楼ID不能为空"));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教室类型 ID 为空记失败")
    void import_nullType_fails()
    {
        BrmClassroom row = importRow("A101", 10L, null, 50);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教室类型ID不能为空"));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：容量非正记失败")
    void import_badCapacity_fails()
    {
        BrmClassroom row = importRow("A101", 10L, 20L, 0);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教室容量必须为正整数"));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教学楼不存在记失败，不继续查类型")
    void import_buildingNotExist_fails()
    {
        BrmClassroom row = importRow("A101", 99L, 20L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(99L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教学楼ID 99 不存在"));
        verify(brmClassroomTypeMapper, never()).selectBrmClassroomTypeByTypeId(anyLong());
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教室类型不存在记失败")
    void import_typeNotExist_fails()
    {
        BrmClassroom row = importRow("A101", 10L, 88L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(88L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("教室类型ID 88 不存在"));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：教学楼+名称无重复则新增，缺省状态补 0、补创建人/时间")
    void import_newRoom_insertsWithDefaults()
    {
        BrmClassroom row = importRow("A101", 10L, 20L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(20L)).thenReturn(new BrmClassroomType());
        when(brmClassroomMapper.selectByBuildingAndName(10L, "A101")).thenReturn(null);

        String result = classroomService.importClassroom(Collections.singletonList(row), "admin", false);

        assertEquals("0", row.getStatus());
        assertEquals("admin", row.getCreateBy());
        assertTrue(row.getCreateTime() != null);
        assertTrue(result.contains("全部导入成功"));
        verify(brmClassroomMapper).insertBrmClassroom(row);
        verify(brmClassroomMapper, never()).updateBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：业务键已存在且开启更新支持，回填主键并走更新")
    void import_duplicateWithUpdateSupport_updates()
    {
        BrmClassroom row = importRow("A101", 10L, 20L, 50);
        BrmClassroom existing = room(77L);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(20L)).thenReturn(new BrmClassroomType());
        when(brmClassroomMapper.selectByBuildingAndName(10L, "A101")).thenReturn(existing);

        String result = classroomService.importClassroom(Collections.singletonList(row), "admin", true);

        assertEquals(77L, row.getClassroomId());
        assertEquals("admin", row.getUpdateBy());
        assertTrue(result.contains("更新成功"));
        verify(brmClassroomMapper).updateBrmClassroom(row);
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：业务键已存在且未开启更新支持，记失败抛异常不写库")
    void import_duplicateWithoutUpdateSupport_fails()
    {
        BrmClassroom row = importRow("A101", 10L, 20L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(20L)).thenReturn(new BrmClassroomType());
        when(brmClassroomMapper.selectByBuildingAndName(10L, "A101")).thenReturn(room(77L));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("在该教学楼已存在"));
        verify(brmClassroomMapper, never()).insertBrmClassroom(any());
        verify(brmClassroomMapper, never()).updateBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：既有成功又有失败行时不回滚，返回部分完成汇总")
    void import_partialFailure_returnsSummary()
    {
        BrmClassroom ok = importRow("A101", 10L, 20L, 50);
        BrmClassroom bad = importRow("", 10L, 20L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(20L)).thenReturn(new BrmClassroomType());
        when(brmClassroomMapper.selectByBuildingAndName(eq(10L), any())).thenReturn(null);

        String result = classroomService.importClassroom(Arrays.asList(ok, bad), "admin", false);

        assertTrue(result.startsWith("导入完成"));
        assertTrue(result.contains("成功 1 条"));
        assertTrue(result.contains("失败 1 条"));
        verify(brmClassroomMapper, times(1)).insertBrmClassroom(any());
    }

    @Test
    @DisplayName("导入：写库抛异常被逐行捕获计入失败，不中断后续行")
    void import_mapperThrows_collectedAsFailure()
    {
        BrmClassroom row = importRow("A101", 10L, 20L, 50);
        when(brmBuildingMapper.selectBrmBuildingByBuildingId(10L)).thenReturn(new BrmBuilding());
        when(brmClassroomTypeMapper.selectBrmClassroomTypeByTypeId(20L)).thenReturn(new BrmClassroomType());
        when(brmClassroomMapper.selectByBuildingAndName(10L, "A101")).thenReturn(null);
        when(brmClassroomMapper.insertBrmClassroom(any())).thenThrow(new RuntimeException("约束冲突"));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> classroomService.importClassroom(Collections.singletonList(row), "admin", false));
        assertTrue(ex.getMessage().contains("约束冲突"));
    }
}
