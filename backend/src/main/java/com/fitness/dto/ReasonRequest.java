package com.fitness.dto;

import jakarta.validation.constraints.Size;

/** 业务操作的可选说明。 */
public class ReasonRequest {
    @Size(max = 500, message = "操作原因长度不能超过 500 个字符")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
