package com.fitness.dto;

import com.fitness.common.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 管理员变更系统账号状态。 */
public class AccountStatusRequest {
    @Positive(message = "账号编号必须大于 0")
    private Long userId;

    @NotNull(message = "账号状态不能为空")
    private AccountStatus status;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }
}
