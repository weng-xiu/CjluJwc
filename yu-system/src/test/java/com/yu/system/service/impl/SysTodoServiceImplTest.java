package com.yu.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.system.domain.SysTodo;
import com.yu.system.domain.SysTodoCompletedStat;
import com.yu.system.mapper.SysServiceRatingMapper;
import com.yu.system.mapper.SysTodoMapper;

/**
 * 统一待办服务测试（F6）：待办读取、办结与「已评价」标记回填。
 */
@ExtendWith(MockitoExtension.class)
class SysTodoServiceImplTest
{
    @Mock
    private SysTodoMapper sysTodoMapper;

    @Mock
    private SysServiceRatingMapper sysServiceRatingMapper;

    @InjectMocks
    private SysTodoServiceImpl service;

    @Test
    @DisplayName("按 ID 查询与按业务类型聚合已办时效原样委托")
    void selectDelegates()
    {
        SysTodo todo = new SysTodo();
        when(sysTodoMapper.selectById(1L)).thenReturn(todo);
        List<SysTodoCompletedStat> stats = Collections.singletonList(new SysTodoCompletedStat());
        when(sysTodoMapper.selectCompletedStats()).thenReturn(stats);

        assertSame(todo, service.selectTodoById(1L));
        assertSame(stats, service.selectCompletedStats());
    }

    @Test
    @DisplayName("待办列表回填当前接收人已评价标记")
    void selectTodoList_marksRatedFlag()
    {
        SysTodo first = todo(10L);
        SysTodo second = todo(11L);
        SysTodo query = new SysTodo();
        query.setReceiverId(100L);
        when(sysTodoMapper.selectList(query)).thenReturn(List.of(first, second));
        when(sysServiceRatingMapper.selectRatedTodoIds(100L)).thenReturn(List.of(10L));

        List<SysTodo> list = service.selectTodoList(query);

        assertTrue(list.get(0).getRated());
        assertFalse(list.get(1).getRated());
    }

    @Test
    @DisplayName("无接收人条件或无评价记录时不查询评价表")
    void selectTodoList_skipsRatingLookupWhenNotNeeded()
    {
        SysTodo query = new SysTodo();
        when(sysTodoMapper.selectList(query)).thenReturn(Collections.singletonList(todo(10L)));
        assertNull(service.selectTodoList(query).get(0).getRated());

        SysTodo withReceiver = new SysTodo();
        withReceiver.setReceiverId(100L);
        when(sysTodoMapper.selectList(withReceiver)).thenReturn(Collections.singletonList(todo(10L)));
        when(sysServiceRatingMapper.selectRatedTodoIds(100L)).thenReturn(Collections.emptyList());
        assertNull(service.selectTodoList(withReceiver).get(0).getRated());
    }

    @Test
    @DisplayName("新增/办结/待办数委托并补默认状态与创建时间")
    void writeMethodsDelegate()
    {
        SysTodo todo = new SysTodo();
        when(sysTodoMapper.insert(any(SysTodo.class))).thenReturn(1);
        when(sysTodoMapper.complete(5L, 100L)).thenReturn(1);
        when(sysTodoMapper.countPending(100L)).thenReturn(3);

        assertEquals(1, service.createTodo(todo));
        assertEquals("0", todo.getStatus());
        assertNotNull(todo.getCreateTime());
        assertEquals(1, service.completeTodo(5L, 100L));
        assertEquals(3, service.countPending(100L));
        verify(sysTodoMapper).insert(todo);
    }

    private SysTodo todo(Long id)
    {
        SysTodo todo = new SysTodo();
        todo.setTodoId(id);
        return todo;
    }
}
