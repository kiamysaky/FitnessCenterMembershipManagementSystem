package com.fitness.config.security;

import com.fitness.common.enums.Role;

/** 当前请求的已认证身份，取自数据库中的有效账号。 */
public final class LoginUser {
    public static final String ATTRIBUTE = "fitnessLoginUser";

    private final long userId;
    private final String username;
    private final String realName;
    private final Role role;
    private final Long memberId;
    private final Long coachId;

    public LoginUser(long userId, String username, String realName, Role role, Long memberId, Long coachId) {
        this.userId = userId;
        this.username = username;
        this.realName = realName;
        this.role = role;
        this.memberId = memberId;
        this.coachId = coachId;
    }

    public long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public Role getRole() {
        return role;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getCoachId() {
        return coachId;
    }
}
