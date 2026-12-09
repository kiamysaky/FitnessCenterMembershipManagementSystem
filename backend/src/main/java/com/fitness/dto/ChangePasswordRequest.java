package com.fitness.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChangePasswordRequest {
    @NotBlank(message = "旧密码不能为空")
    @Size(max = 72, message = "长度不能超过 72 个字符")
    private String oldPassword;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 72, message = "密码长度须为 6 至 72 个字符")
    private String newPassword;

    public String getOldPassword() {
        return oldPassword;
    }

    public void setOldPassword(String oldPassword) {
        this.oldPassword = oldPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
