package com.yu.brm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import com.yu.brm.domain.BrmTeacherQualification;
import com.yu.brm.mapper.BrmTeacherQualificationMapper;

/**
 * 教师授课资格服务测试（G5 覆盖率爬坡 · V6.26 · yu-brm）。
 *
 * <p>薄 CRUD 服务：查询纯委托、写操作只补时间戳、删除透传。纯 Mockito，不启容器。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BrmTeacherQualificationServiceImplTest
{
    @Mock
    private BrmTeacherQualificationMapper brmTeacherQualificationMapper;

    @InjectMocks
    private BrmTeacherQualificationServiceImpl teacherQualificationService;

    private BrmTeacherQualification qualification(Long id)
    {
        BrmTeacherQualification q = new BrmTeacherQualification();
        q.setQualId(id);
        return q;
    }

    @Test
    @DisplayName("只读方法：主键与列表查询原样透传")
    void readMethods_delegate()
    {
        BrmTeacherQualification one = qualification(1L);
        when(brmTeacherQualificationMapper.selectBrmTeacherQualificationByQualId(1L)).thenReturn(one);
        when(brmTeacherQualificationMapper.selectBrmTeacherQualificationList(any()))
                .thenReturn(Collections.singletonList(one));

        assertSame(one, teacherQualificationService.selectBrmTeacherQualificationByQualId(1L));
        assertEquals(1,
                teacherQualificationService.selectBrmTeacherQualificationList(new BrmTeacherQualification()).size());
    }

    @Test
    @DisplayName("新增/修改：补齐创建/更新时间并透传 Mapper")
    void insertAndUpdate_setTimestamps()
    {
        BrmTeacherQualification q = qualification(null);
        when(brmTeacherQualificationMapper.insertBrmTeacherQualification(q)).thenReturn(1);
        assertEquals(1, teacherQualificationService.insertBrmTeacherQualification(q));
        assertTrue(q.getCreateTime() != null);

        BrmTeacherQualification u = qualification(2L);
        when(brmTeacherQualificationMapper.updateBrmTeacherQualification(u)).thenReturn(1);
        assertEquals(1, teacherQualificationService.updateBrmTeacherQualification(u));
        assertTrue(u.getUpdateTime() != null);
    }

    @Test
    @DisplayName("删除：单个与批量删除原样透传")
    void delete_delegates()
    {
        when(brmTeacherQualificationMapper.deleteBrmTeacherQualificationByQualId(1L)).thenReturn(1);
        Long[] ids = { 1L, 2L };
        when(brmTeacherQualificationMapper.deleteBrmTeacherQualificationByQualIds(ids)).thenReturn(2);

        assertEquals(1, teacherQualificationService.deleteBrmTeacherQualificationByQualId(1L));
        assertEquals(2, teacherQualificationService.deleteBrmTeacherQualificationByQualIds(ids));
        verify(brmTeacherQualificationMapper).deleteBrmTeacherQualificationByQualId(1L);
    }
}
