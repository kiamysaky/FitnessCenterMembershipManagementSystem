package com.fitness.vo;

/** 登录成功后返回令牌与用户资料。 */
public final class LoginVO {
    private final String token;
    private final UserVO user;

    public LoginVO(String token, UserVO user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public UserVO getUser() {
        return user;
    }
}
