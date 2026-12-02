package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.brm.domain.BrmAcademicYear;
import com.yu.brm.mapper.BrmAcademicYearMapper;
import com.yu.common.exception.ServiceException;

/**
 * 学年服务业务规则测试（G5 覆盖率爬坡 · V6.23 · yu-brm）。
 *
 * <p>锁定学年名称唯一（更新排除自身）与写操作时间戳补齐。删除无占用守卫，
 * 直接透传 Mapper，单测验证透传行为即可。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmAcademicYearServiceImplTest
{
    @Mock
    private BrmAcademicYearMapper brmAcademicYearMapper;

    @InjectMocks
    private BrmAcademicYearServiceImpl academicYearService;

    private BrmAcademicYear year(Long id, String name)
    {
        BrmAcademicYear y = new BrmAcademicYear();
        y.setYearId(id);
        y.setYearName(name);
        return y;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmAcademicYear one = year(1L, "2026-2027");
        when(brmAcademicYearMapper.selectBrmAcademicYearByYearId(1L)).thenReturn(one);
        when(brmAcademicYearMapper.selectBrmAcademicYearList(any())).thenReturn(Collections.singletonList(one));

        assertSame(one, academicYearService.selectBrmAcademicYearByYearId(1L));
        assertEquals(1, academicYearService.selectBrmAcademicYearList(new BrmAcademicYear()).size());
    }

    @Test
    @DisplayName("新增：无同名学年放行并补创建时间")
    void insert_noConflictSucceeds()
    {
        BrmAcademicYear y = year(null, "2026-2027");
        when(brmAcademicYearMapper.selectBrmAcademicYearList(any())).thenReturn(Collections.emptyList());
        when(brmAcademicYearMapper.insertBrmAcademicYear(y)).thenReturn(1);

        assertEquals(1, academicYearService.insertBrmAcademicYear(y));
        assertTrue(y.getCreateTime() != null);
    }

    @Test
    @DisplayName("新增：学年名称重复，抛业务异常且不插入")
    void insert_duplicateRejected()
    {
        BrmAcademicYear y = year(null, "2026-2027");
        when(brmAcademicYearMapper.selectBrmAcademicYearList(any()))
                .thenReturn(Collections.singletonList(year(9L, "2026-2027")));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> academicYearService.insertBrmAcademicYear(y));
        assertTrue(ex.getMessage().contains("已存在"));
        verify(brmAcademicYearMapper, never()).insertBrmAcademicYear(any());
    }

    @Test
    @DisplayName("修改：同名记录即自身，放行并补更新时间")
    void update_selfMatchPasses()
    {
        BrmAcademicYear y = year(3L, "2026-2027");
        when(brmAcademicYearMapper.selectBrmAcademicYearList(any()))
                .thenReturn(Collections.singletonList(year(3L, "2026-2027")));
        when(brmAcademicYearMapper.updateBrmAcademicYear(y)).thenReturn(1);

        assertEquals(1, academicYearService.updateBrmAcademicYear(y));
        assertTrue(y.getUpdateTime() != null);
    }

    @Test
    @DisplayName("修改：同名记录属于别的学年，判重拒绝")
    void update_otherConflictRejected()
    {
        BrmAcademicYear y = year(3L, "2026-2027");
        when(brmAcademicYearMapper.selectBrmAcademicYearList(any()))
                .thenReturn(Collections.singletonList(year(7L, "2026-2027")));

        assertThrows(ServiceException.class, () -> academicYearService.updateBrmAcademicYear(y));
        verify(brmAcademicYearMapper, never()).updateBrmAcademicYear(any());
    }

    @Test
    @DisplayName("删除单个/批量：无占用守卫，直接透传 Mapper 与数组")
    void delete_delegates()
    {
        when(brmAcademicYearMapper.deleteBrmAcademicYearByYearId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmAcademicYearMapper.deleteBrmAcademicYearByYearIds(ids)).thenReturn(2);

        assertEquals(1, academicYearService.deleteBrmAcademicYearByYearId(1L));
        assertEquals(2, academicYearService.deleteBrmAcademicYearByYearIds(ids));
    }
}
