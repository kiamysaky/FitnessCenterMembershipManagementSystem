package com.fitness.vo;

import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Role;

/** 用户账号与启停状态。 */
public final class AccountVO {
    private final Long id;
    private final String username;
    private final String realName;
    private final String phone;
    private final Role role;
    private final AccountStatus status;
    private final String createdAt;
    private final String updatedAt;

    public AccountVO(Long id, String username, String realName, String phone, Role role, AccountStatus status,
            String createdAt, String updatedAt) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.phone = phone;
        this.role = role;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public String getPhone() {
        return phone;
    }

    public Role getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
