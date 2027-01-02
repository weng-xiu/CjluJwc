package com.yu.oa.workflow.controller.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 加签/会签共用的协同办理人表单。
 *
 * <p>前端历史上两种传法并存：handlers 数组与 handler 逗号分隔串，解析规则收敛到 {@link #resolveHandlers()}，
 * 避免每个动作各自拼装。</p>
 */
public class OaHandlersForm implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 协同办理人列表（数组形态） */
    private List<String> handlers;

    /** 协同办理人（逗号分隔串形态，兼容旧前端） */
    private String handler;

    /** 发起说明 */
    private String reason;

    /** 兼容两种传法，统一解析为办理人列表（保持原顺序，忽略空项） */
    public List<String> resolveHandlers()
    {
        List<String> result = new ArrayList<>();
        if (handlers != null)
        {
            for (String item : handlers)
            {
                if (item != null && !item.trim().isEmpty())
                {
                    result.add(item);
                }
            }
            return result;
        }
        if (handler != null)
        {
            for (String item : handler.split(","))
            {
                if (!item.trim().isEmpty())
                {
                    result.add(item.trim());
                }
            }
        }
        return result;
    }

    public List<String> getHandlers() { return handlers; }
    public void setHandlers(List<String> handlers) { this.handlers = handlers; }

    public String getHandler() { return handler; }
    public void setHandler(String handler) { this.handler = handler; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
