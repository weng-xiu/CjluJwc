package com.yu.system.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.yu.common.constant.UserConstants;

/**
 * 个人修改密码请求，仅暴露服务实际需要的字段。
 *
 * <p>用 DTO 替代裸 Map 是为了让空值与长度在进入业务前就被拦下：{@code BCryptPasswordEncoder}
 * 对 null 明文直接抛 {@code IllegalArgumentException}，旧实现用 Map 时会以 500 透传到前端。</p>
 */
public class UserPasswordChangeRequest
{
    @NotBlank(message = "旧密码不能为空")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = UserConstants.PASSWORD_MIN_LENGTH, max = UserConstants.PASSWORD_MAX_LENGTH,
            message = "密码长度必须在5到20个字符之间")
    private String newPassword;

    public String getOldPassword() { return oldPassword; }
    public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
