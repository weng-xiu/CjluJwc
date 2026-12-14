package com.yu.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.common.utils.date.DateUtils;
import com.yu.system.domain.SysTodo;
import com.yu.system.mapper.SysTodoMapper;

@Service
public class SysTodoServiceImpl
{
    @Autowired
    private SysTodoMapper sysTodoMapper;

    public List<SysTodo> selectTodoList(SysTodo query)
    {
        return sysTodoMapper.selectList(query);
    }

    public int createTodo(SysTodo todo)
    {
        todo.setStatus("0");
        todo.setCreateTime(DateUtils.getNowDate());
        return sysTodoMapper.insert(todo);
    }

    public int completeTodo(Long todoId, Long receiverId)
    {
        return sysTodoMapper.complete(todoId, receiverId);
    }

    public int countPending(Long receiverId)
    {
        return sysTodoMapper.countPending(receiverId);
    }
}
