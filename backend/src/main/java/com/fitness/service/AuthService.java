package com.fitness.service;

import com.fitness.config.security.LoginUser;
import com.fitness.dto.ChangePasswordRequest;
import com.fitness.dto.LoginRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.dto.SmsLoginRequest;
import com.fitness.dto.UpdateProfileRequest;
import com.fitness.vo.LoginVO;
import com.fitness.vo.UserVO;

public interface AuthService {
    /** 校验账号或手机号与密码，签发访问令牌。 */
    LoginVO login(LoginRequest request);

    /** 仅在演示开关开启时允许活跃会员凭手机号和占位验证码登录。 */
    LoginVO smsLogin(SmsLoginRequest request);

    /** 记录已认证用户的退出操作。 */
    void logout(LoginUser operator);

    /** 自助注册普通会员。 */
    UserVO register(RegisterRequest request);

    /** 校验令牌与当前账号状态并解析登录身份。 */
    LoginUser authenticate(String token);

    /** 获取当前登录用户资料。 */
    UserVO me(LoginUser operator);

    /** 修改当前用户的基础信息和联系方式。 */
    UserVO updateProfile(UpdateProfileRequest request, LoginUser operator);

    /** 验证旧密码后更新 BCrypt 哈希。 */
    void changePassword(ChangePasswordRequest request, LoginUser operator);
}
