package com.yu.system.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.common.utils.date.DateUtils;
import com.yu.system.domain.SysTodo;
import com.yu.system.domain.SysTodoCompletedStat;
import com.yu.system.mapper.SysServiceRatingMapper;
import com.yu.system.mapper.SysTodoMapper;

@Service
public class SysTodoServiceImpl
{
    @Autowired
    private SysTodoMapper sysTodoMapper;

    @Autowired
    private SysServiceRatingMapper sysServiceRatingMapper;

    public SysTodo selectTodoById(Long todoId)
    {
        return sysTodoMapper.selectById(todoId);
    }

    public List<SysTodo> selectTodoList(SysTodo query)
    {
        List<SysTodo> list = sysTodoMapper.selectList(query);
        // F6：给列表回填「当前接收人是否已评价」，供门户隐藏已评价待办的入口
        if (query != null && query.getReceiverId() != null && list != null && !list.isEmpty())
        {
            List<Long> ratedIds = sysServiceRatingMapper.selectRatedTodoIds(query.getReceiverId());
            if (ratedIds != null && !ratedIds.isEmpty())
            {
                Set<Long> ratedSet = new HashSet<>(ratedIds);
                for (SysTodo todo : list)
                {
                    todo.setRated(ratedSet.contains(todo.getTodoId()));
                }
            }
        }
        return list;
    }

    /** F6：按业务类型聚合已办数量与处理耗时 */
    public List<SysTodoCompletedStat> selectCompletedStats()
    {
        return sysTodoMapper.selectCompletedStats();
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
