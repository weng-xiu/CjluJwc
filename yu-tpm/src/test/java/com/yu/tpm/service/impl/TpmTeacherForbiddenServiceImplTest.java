package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.domain.TpmTeacherForbidden;
import com.yu.tpm.mapper.TpmTeacherForbiddenMapper;

/**
 * 教师禁排时间片服务单元测试（G5 覆盖率爬坡 · V6.58）。
 *
 * <p>纯 Mockito 隔离禁排 Mapper，覆盖星期/节次窗口校验、状态默认值与增删改委托。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTeacherForbiddenServiceImplTest {

    private static final Long FORBIDDEN_ID = 61L;

    @Mock
    private TpmTeacherForbiddenMapper tpmTeacherForbiddenMapper;

    @InjectMocks
    private TpmTeacherForbiddenServiceImpl service;

    @BeforeEach
    void setUp() {
        when(tpmTeacherForbiddenMapper.insertTpmTeacherForbidden(any())).thenReturn(1);
        when(tpmTeacherForbiddenMapper.updateTpmTeacherForbidden(any())).thenReturn(1);
        when(tpmTeacherForbiddenMapper.deleteTpmTeacherForbiddenByForbiddenId(any())).thenReturn(1);
        when(tpmTeacherForbiddenMapper.deleteTpmTeacherForbiddenByForbiddenIds(any())).thenReturn(2);
    }

    private TpmTeacherForbidden forbidden() {
        TpmTeacherForbidden f = new TpmTeacherForbidden();
        f.setForbiddenId(FORBIDDEN_ID);
        f.setWeekDay(2);
        f.setStartPeriod(3);
        f.setEndPeriod(4);
        return f;
    }

    @Test
    @DisplayName("详情、列表与删除直通 Mapper")
    void delegates() {
        when(tpmTeacherForbiddenMapper.selectTpmTeacherForbiddenByForbiddenId(FORBIDDEN_ID))
                .thenReturn(forbidden());
        when(tpmTeacherForbiddenMapper.selectTpmTeacherForbiddenList(any()))
                .thenReturn(Collections.singletonList(forbidden()));

        assertEquals(Integer.valueOf(2), service.selectTpmTeacherForbiddenByForbiddenId(FORBIDDEN_ID).getWeekDay());
        assertEquals(1, service.selectTpmTeacherForbiddenList(new TpmTeacherForbidden()).size());
        assertEquals(1, service.deleteTpmTeacherForbiddenByForbiddenId(FORBIDDEN_ID));
        assertEquals(2, service.deleteTpmTeacherForbiddenByForbiddenIds(new Long[] { 1L, 2L }));
    }

    @Test
    @DisplayName("新增：状态为空或空串时默认待生效并写创建时间")
    void insertDefaults() {
        TpmTeacherForbidden f = forbidden();
        f.setStatus(null);

        assertEquals(1, service.insertTpmTeacherForbidden(f));
        assertEquals("0", f.getStatus());
        assertNotNull(f.getCreateTime());

        TpmTeacherForbidden emptyStatus = forbidden();
        emptyStatus.setStatus("");
        service.insertTpmTeacherForbidden(emptyStatus);
        assertEquals("0", emptyStatus.getStatus());
    }

    @Test
    @DisplayName("新增：显式状态保持，边界星期 1 与 7 合法")
    void insertExplicitStatus() {
        TpmTeacherForbidden f = forbidden();
        f.setStatus("1");
        f.setWeekDay(1);

        service.insertTpmTeacherForbidden(f);
        assertEquals("1", f.getStatus());

        f.setWeekDay(7);
        assertEquals(1, service.insertTpmTeacherForbidden(f));
    }

    @Test
    @DisplayName("新增：星期越界拒绝")
    void insertInvalidWeekDay() {
        TpmTeacherForbidden zero = forbidden();
        zero.setWeekDay(0);
        assertTrue(assertThrows(ServiceException.class,
                () -> service.insertTpmTeacherForbidden(zero)).getMessage().contains("星期非法"));

        TpmTeacherForbidden eight = forbidden();
        eight.setWeekDay(8);
        assertThrows(ServiceException.class, () -> service.insertTpmTeacherForbidden(eight));
    }

    @Test
    @DisplayName("新增：结束节次早于开始节次拒绝")
    void insertInvalidPeriodWindow() {
        TpmTeacherForbidden f = forbidden();
        f.setStartPeriod(5);
        f.setEndPeriod(4);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.insertTpmTeacherForbidden(f));
        assertTrue(ex.getMessage().contains("结束节次不能早于开始节次"));
    }

    @Test
    @DisplayName("新增：星期或节次缺失时跳过校验")
    void insertSkipsValidationWhenNull() {
        TpmTeacherForbidden f = forbidden();
        f.setWeekDay(null);
        f.setStartPeriod(null);
        f.setEndPeriod(null);

        assertEquals(1, service.insertTpmTeacherForbidden(f));

        TpmTeacherForbidden openEnd = forbidden();
        openEnd.setEndPeriod(null);
        assertEquals(1, service.insertTpmTeacherForbidden(openEnd));
    }

    @Test
    @DisplayName("修改：合法窗口刷新更新时间并落库")
    void update() {
        TpmTeacherForbidden f = forbidden();

        assertEquals(1, service.updateTpmTeacherForbidden(f));
        assertNotNull(f.getUpdateTime());
        verify(tpmTeacherForbiddenMapper).updateTpmTeacherForbidden(f);
    }

    @Test
    @DisplayName("修改：非法星期同样拒绝")
    void updateInvalidWeekDay() {
        TpmTeacherForbidden f = forbidden();
        f.setWeekDay(9);

        assertThrows(ServiceException.class, () -> service.updateTpmTeacherForbidden(f));
    }
}
