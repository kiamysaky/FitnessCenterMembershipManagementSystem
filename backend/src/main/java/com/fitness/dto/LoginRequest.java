package com.fitness.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class LoginRequest {
    @JsonAlias({"username", "phone"})
    @NotBlank(message = "账号或手机号不能为空")
    @Size(max = 50, message = "长度不能超过 50 个字符")
    private String account;

    @NotBlank(message = "密码不能为空")
    @Size(max = 72, message = "长度不能超过 72 个字符")
    private String password;

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
