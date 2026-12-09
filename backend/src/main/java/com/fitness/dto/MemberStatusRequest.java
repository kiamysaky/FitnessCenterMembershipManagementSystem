package com.fitness.dto;

import com.fitness.common.enums.MemberStatus;
import jakarta.validation.constraints.NotNull;

public class MemberStatusRequest {
    @NotNull(message = "会员状态不能为空")
    private MemberStatus status;

    public MemberStatus getStatus() {
        return status;
    }

    public void setStatus(MemberStatus status) {
        this.status = status;
    }
}
