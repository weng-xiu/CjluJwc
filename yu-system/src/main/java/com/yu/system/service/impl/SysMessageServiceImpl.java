package com.yu.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.yu.common.utils.date.DateUtils;
import com.yu.system.domain.SysMessage;
import com.yu.system.mapper.SysMessageMapper;

@Service
public class SysMessageServiceImpl
{
    @Autowired
    private SysMessageMapper sysMessageMapper;

    public List<SysMessage> selectMessageList(SysMessage query)
    {
        return sysMessageMapper.selectList(query);
    }

    public int sendMessage(SysMessage message)
    {
        message.setReadStatus("0");
        message.setCreateTime(DateUtils.getNowDate());
        return sysMessageMapper.insert(message);
    }

    public int batchSendMessages(List<SysMessage> messages)
    {
        for (SysMessage msg : messages)
        {
            msg.setReadStatus("0");
            msg.setCreateTime(DateUtils.getNowDate());
        }
        return sysMessageMapper.batchInsert(messages);
    }

    public int markRead(Long messageId, Long receiverId)
    {
        return sysMessageMapper.markRead(messageId, receiverId);
    }

    public int markAllRead(Long receiverId)
    {
        return sysMessageMapper.markAllRead(receiverId);
    }

    public int countUnread(Long receiverId)
    {
        return sysMessageMapper.countUnread(receiverId);
    }
}
