package com.yu.system.facade;

import java.util.List;
import java.util.Map;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.office.OfficeTask;
import com.yu.common.utils.bean.FieldChange;
import com.yu.system.domain.SysMessage;
import com.yu.system.domain.SysNotice;
import com.yu.system.domain.SysPrintRecord;
import com.yu.system.domain.SysTodo;

/**
 * 系统域协作门面（A-2）。
 *
 * <p>其他业务模块（学籍、教务、办公、门户、定时任务、数据交换）只能通过本门面使用系统域能力，
 * 不再直接依赖 {@code com.yu.system.service.impl} 下的具体实现。门面只暴露跨模块实际使用的方法，
 * 后续如需把 system 拆为独立进程，可在此替换为远程实现而不改调用方。</p>
 *
 * @author cjlu
 */
public interface SystemCollaborationFacade
{
    /**
     * 提交 AI 对话任务。
     *
     * @param question 问题
     * @param scene    场景
     * @return 异步任务
     */
    OfficeTask submit(String question, String scene);

    /**
     * 大模型通道是否启用。
     *
     * @return true 启用
     */
    boolean isEnabled();

    /**
     * 大模型通道描述。
     *
     * @return 引擎说明
     */
    String describeEngine();

    /**
     * 按参数键读取系统参数。
     *
     * @param configKey 参数键
     * @return 参数值
     */
    String selectConfigByKey(String configKey);

    /**
     * 记录字段级数据变更。
     *
     * @param entityType      实体类型
     * @param entityTypeLabel 实体类型中文名
     * @param bizId           业务主键
     * @param changes         字段变更列表
     */
    void recordDiff(String entityType, String entityTypeLabel, String bizId, List<FieldChange> changes);

    /**
     * 新增通知公告。
     *
     * @param notice 公告
     * @return 影响行数
     */
    int insertNotice(SysNotice notice);

    /**
     * 生成 AI 推荐问题。
     *
     * @param limit 条数
     * @return 问题列表
     */
    List<String> suggestQuestions(int limit);

    /**
     * 按部门 ID 查询部门。
     *
     * @param deptId 部门 ID
     * @return 部门
     */
    SysDept selectDeptById(Long deptId);

    /**
     * 统计未读消息数。
     *
     * @param receiverId 接收人 ID
     * @return 未读数
     */
    int countUnread(Long receiverId);

    /**
     * 全部标记已读。
     *
     * @param receiverId 接收人 ID
     * @return 影响行数
     */
    int markAllRead(Long receiverId);

    /**
     * 标记单条消息已读。
     *
     * @param messageId  消息 ID
     * @param receiverId 接收人 ID
     * @return 影响行数
     */
    int markRead(Long messageId, Long receiverId);

    /**
     * 查询消息列表。
     *
     * @param query 查询条件
     * @return 消息列表
     */
    List<SysMessage> selectMessageList(SysMessage query);

    /**
     * 站内信 + 邮件/短信通知。
     *
     * @param receiverUserId 接收用户 ID
     * @param msgType        消息类型
     * @param title          标题
     * @param content        内容
     * @param businessType   业务类型
     * @param businessId     业务 ID
     * @param mail           是否发邮件
     * @param sms            是否发短信
     */
    void notifyUser(Long receiverUserId, String msgType, String title, String content, String businessType,
            Long businessId, boolean mail, boolean sms);

    /**
     * 站内信通知。
     *
     * @param receiverUserId 接收用户 ID
     * @param msgType        消息类型
     * @param title          标题
     * @param content        内容
     * @param businessType   业务类型
     * @param businessId     业务 ID
     */
    void notifyUserSite(Long receiverUserId, String msgType, String title, String content, String businessType,
            Long businessId);

    /**
     * 发放凭证。
     *
     * @param bizType    业务类型
     * @param bizId      业务 ID
     * @param semesterId 学期 ID
     * @param channel    渠道
     * @return 凭证凭证号
     */
    String issue(String bizType, Long bizId, Long semesterId, String channel);

    /**
     * 发放凭证（可校验归属）。
     *
     * @param bizType      业务类型
     * @param bizId        业务 ID
     * @param semesterId   学期 ID
     * @param channel      渠道
     * @param enforceOwner 是否校验归属
     * @return 凭证凭证号
     */
    String issue(String bizType, Long bizId, Long semesterId, String channel, boolean enforceOwner);

    /**
     * 渲染凭证。
     *
     * @param bizType    业务类型
     * @param bizId      业务 ID
     * @param semesterId 学期 ID
     * @return 渲染内容
     */
    String render(String bizType, Long bizId, Long semesterId);

    /**
     * 渲染凭证（可校验归属）。
     *
     * @param bizType      业务类型
     * @param bizId        业务 ID
     * @param semesterId   学期 ID
     * @param enforceOwner 是否校验归属
     * @return 渲染内容
     */
    String render(String bizType, Long bizId, Long semesterId, boolean enforceOwner);

    /**
     * 按发放记录渲染凭证。
     *
     * @param recordId 记录 ID
     * @return 渲染内容
     */
    String renderByRecord(Long recordId);

    /**
     * 查询我的监考安排。
     *
     * @param userId 用户 ID
     * @return 监考列表
     */
    List<Map<String, Object>> selectMyInvigilations(Long userId);

    /**
     * 查询我的考场座位。
     *
     * @param userId 用户 ID
     * @return 座位列表
     */
    List<Map<String, Object>> selectMySeats(Long userId);

    /**
     * 按 ID 查询发放记录。
     *
     * @param recordId 记录 ID
     * @return 发放记录
     */
    SysPrintRecord selectRecordById(Long recordId);

    /**
     * 查询发放记录列表。
     *
     * @param sysPrintRecord 查询条件
     * @return 记录列表
     */
    List<SysPrintRecord> selectRecordList(SysPrintRecord sysPrintRecord);

    /**
     * 由用户 ID 查学生 ID。
     *
     * @param userId 用户 ID
     * @return 学生 ID
     */
    Long selectStudentIdByUserId(Long userId);

    /**
     * 办结待办。
     *
     * @param todoId     待办 ID
     * @param receiverId 接收人 ID
     * @return 影响行数
     */
    int completeTodo(Long todoId, Long receiverId);

    /**
     * 统计待办数。
     *
     * @param receiverId 接收人 ID
     * @return 待办数
     */
    int countPending(Long receiverId);

    /**
     * 查询待办列表。
     *
     * @param query 查询条件
     * @return 待办列表
     */
    List<SysTodo> selectTodoList(SysTodo query);

    /**
     * F6：门户待办办结后提交好差评。
     *
     * @param todoId    待办 ID
     * @param score     评分（1~5）
     * @param content   评价内容（可空）
     * @param raterId   评价人用户 ID
     * @param raterName 评价人用户名
     * @return 影响行数
     */
    int submitTodoRating(Long todoId, Integer score, String content, Long raterId, String raterName);

    /**
     * 按用户 ID 查询用户。
     *
     * @param userId 用户 ID
     * @return 用户
     */
    SysUser selectUserById(Long userId);

    /**
     * 按用户名查询用户。
     *
     * @param userName 用户名
     * @return 用户
     */
    SysUser selectUserByUserName(String userName);
}
