package com.fitness.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 会员演示登录请求，验证码仅作占位并校验格式。 */
public class SmsLoginRequest {
    @JsonAlias({"mobile", "account"})
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "[0-9]{11}", message = "请输入 11 位手机号")
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Size(min = 4, max = 10, message = "验证码长度须为 4 至 10 个字符")
    private String code;

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}
