package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.PublicEndpoint;
import com.fitness.dto.ChangePasswordRequest;
import com.fitness.dto.LoginRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.dto.SmsLoginRequest;
import com.fitness.dto.UpdateProfileRequest;
import com.fitness.service.AuthService;
import com.fitness.vo.LoginVO;
import com.fitness.vo.UserVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 对外提供认证与个人资料接口。 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    /** 通过账号或手机号登录。 */
    @PostMapping("/login")
    @PublicEndpoint
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(service.login(request));
    }

    /** 会员使用手机号与占位验证码进行演示登录。 */
    @PostMapping("/sms-login")
    @PublicEndpoint
    public Result<LoginVO> smsLogin(@Valid @RequestBody SmsLoginRequest request) {
        return Result.ok(service.smsLogin(request));
    }

    /** 记录当前用户退出登录，客户端负责清除令牌。 */
    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> logout(@RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.logout(operator);
        return Result.ok(null);
    }

    /** 自助注册普通会员。 */
    @PostMapping("/register")
    @PublicEndpoint
    public Result<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(service.register(request));
    }

    /** 获取当前用户资料与档案摘要。 */
    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public Result<UserVO> me(@RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.me(operator));
    }

    /** 更新当前用户的个人资料。 */
    @PutMapping("/profile")
    @SecurityRequirement(name = "bearerAuth")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request,
                                        @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.updateProfile(request, operator));
    }

    /** 验证旧密码并修改登录密码。 */
    @PutMapping("/password")
    @SecurityRequirement(name = "bearerAuth")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                       @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.changePassword(request, operator);
        return Result.ok(null);
    }
}
