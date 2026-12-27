package com.yu.system.notify;

/**
 * 第三方消息推送通道抽象（F8：企业微信 / 钉钉待办与预警推送）。
 *
 * <p>与 {@link SmsSender} 同思路：默认实现按 {@code sys_config} 中已启用的渠道推送；
 * 业务侧只依赖本接口，后续切换供应商或改为独立消息服务时无需改动调用方。</p>
 */
public interface ThirdPartyNotifySender
{
    /**
     * 按系统用户名推送文本消息到已启用的第三方渠道。
     *
     * @param userName 系统用户名（对应第三方 userid / unionId）
     * @param title    标题
     * @param content  正文
     * @return 实际发送成功的渠道（wecom / dingtalk）
     * @throws Exception 所有启用渠道均发送失败时抛出
     */
    String send(String userName, String title, String content) throws Exception;
}
