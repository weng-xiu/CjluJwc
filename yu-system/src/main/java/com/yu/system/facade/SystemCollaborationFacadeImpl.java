package com.yu.system.facade;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.office.OfficeTask;
import com.yu.common.utils.bean.FieldChange;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysNotice;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysTodo;
import com.yu.system.servicedesk.ServiceDeskServiceImpl;
import com.yu.system.service.impl.AiChatTaskServiceImpl;
import com.yu.system.service.impl.AiLlmClientImpl;
import com.yu.system.service.impl.DataChangeAuditServiceImpl;
import com.yu.system.service.impl.SysAiChatServiceImpl;
import com.yu.system.service.impl.SysConfigServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;
import com.yu.system.service.impl.SysMessageServiceImpl;
import com.yu.system.service.impl.SysNoticeServiceImpl;
import com.yu.system.service.impl.SysNotifyServiceImpl;
import com.yu.system.service.impl.SysPrintServiceImpl;
import com.yu.system.service.impl.SysTodoServiceImpl;
import com.yu.system.service.impl.SysUserServiceImpl;

/**
 * 系统域协作门面实现：只做委托，不含业务逻辑。
 *
 * @author cjlu
 */
@Component
public class SystemCollaborationFacadeImpl implements SystemCollaborationFacade
{
    @Autowired
    private AiChatTaskServiceImpl aiChatTaskService;

    @Autowired
    private AiLlmClientImpl aiLlmClient;

    @Autowired
    private SysConfigServiceImpl configService;

    @Autowired
    private DataChangeAuditServiceImpl dataChangeAuditService;

    @Autowired
    private SysNoticeServiceImpl noticeService;

    @Autowired
    private SysAiChatServiceImpl sysAiChatService;

    @Autowired
    private SysDeptServiceImpl sysDeptService;

    @Autowired
    private SysMessageServiceImpl sysMessageService;

    @Autowired
    private SysNotifyServiceImpl sysNotifyService;

    @Autowired
    private SysPrintServiceImpl sysPrintService;

    @Autowired
    private SysTodoServiceImpl sysTodoService;

    @Autowired
    private SysUserServiceImpl sysUserService;

    @Autowired
    private ServiceDeskServiceImpl serviceDeskService;

    @Override
    public OfficeTask submit(String question, String scene)
    {
        return aiChatTaskService.submit(question, scene);
    }

    @Override
    public boolean isEnabled()
    {
        return aiLlmClient.isEnabled();
    }

    @Override
    public String describeEngine()
    {
        return aiLlmClient.describeEngine();
    }

    @Override
    public String selectConfigByKey(String configKey)
    {
        return configService.selectConfigByKey(configKey);
    }

    @Override
    public void recordDiff(String entityType, String entityTypeLabel, String bizId, List<FieldChange> changes)
    {
        dataChangeAuditService.recordDiff(entityType, entityTypeLabel, bizId, changes);
    }

    @Override
    public int insertNotice(SysNotice notice)
    {
        return noticeService.insertNotice(notice);
    }

    @Override
    public List<String> suggestQuestions(int limit)
    {
        return sysAiChatService.suggestQuestions(limit);
    }

    @Override
    public SysDept selectDeptById(Long deptId)
    {
        return sysDeptService.selectDeptById(deptId);
    }

    @Override
    public int countUnread(Long receiverId)
    {
        return sysMessageService.countUnread(receiverId);
    }

    @Override
    public int markAllRead(Long receiverId)
    {
        return sysMessageService.markAllRead(receiverId);
    }

    @Override
    public int markRead(Long messageId, Long receiverId)
    {
        return sysMessageService.markRead(messageId, receiverId);
    }

    @Override
    public List<SysMessage> selectMessageList(SysMessage query)
    {
        return sysMessageService.selectMessageList(query);
    }

    @Override
    public void notifyUser(Long receiverUserId, String msgType, String title, String content, String businessType,
            Long businessId, boolean mail, boolean sms)
    {
        sysNotifyService.notifyUser(receiverUserId, msgType, title, content, businessType, businessId, mail, sms);
    }

    @Override
    public void notifyUserSite(Long receiverUserId, String msgType, String title, String content, String businessType,
            Long businessId)
    {
        sysNotifyService.notifyUserSite(receiverUserId, msgType, title, content, businessType, businessId);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel)
    {
        return sysPrintService.issue(bizType, bizId, semesterId, channel);
    }

    @Override
    public String issue(String bizType, Long bizId, Long semesterId, String channel, boolean enforceOwner)
    {
        return sysPrintService.issue(bizType, bizId, semesterId, channel, enforceOwner);
    }

    @Override
    public String render(String bizType, Long bizId, Long semesterId)
    {
        return sysPrintService.render(bizType, bizId, semesterId);
    }

    @Override
    public String render(String bizType, Long bizId, Long semesterId, boolean enforceOwner)
    {
        return sysPrintService.render(bizType, bizId, semesterId, enforceOwner);
    }

    @Override
    public String renderByRecord(Long recordId)
    {
        return sysPrintService.renderByRecord(recordId);
    }

    @Override
    public List<Map<String, Object>> selectMyInvigilations(Long userId)
    {
        return sysPrintService.selectMyInvigilations(userId);
    }

    @Override
    public List<Map<String, Object>> selectMySeats(Long userId)
    {
        return sysPrintService.selectMySeats(userId);
    }

    @Override
    public SysPrintRecord selectRecordById(Long recordId)
    {
        return sysPrintService.selectRecordById(recordId);
    }

    @Override
    public List<SysPrintRecord> selectRecordList(SysPrintRecord sysPrintRecord)
    {
        return sysPrintService.selectRecordList(sysPrintRecord);
    }

    @Override
    public Long selectStudentIdByUserId(Long userId)
    {
        return sysPrintService.selectStudentIdByUserId(userId);
    }

    @Override
    public int completeTodo(Long todoId, Long receiverId)
    {
        return sysTodoService.completeTodo(todoId, receiverId);
    }

    @Override
    public int countPending(Long receiverId)
    {
        return sysTodoService.countPending(receiverId);
    }

    @Override
    public List<SysTodo> selectTodoList(SysTodo query)
    {
        return sysTodoService.selectTodoList(query);
    }

    @Override
    public int submitTodoRating(Long todoId, Integer score, String content, Long raterId, String raterName)
    {
        return serviceDeskService.submitRating(todoId, score, content, raterId, raterName);
    }

    @Override
    public SysUser selectUserById(Long userId)
    {
        return sysUserService.selectUserById(userId);
    }

    @Override
    public SysUser selectUserByUserName(String userName)
    {
        return sysUserService.selectUserByUserName(userName);
    }
}
