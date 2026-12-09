package com.fitness.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Size;

public class CardReasonRequest {
    @JsonAlias("remark")
    @Size(max = 500, message = "长度不能超过 500 个字符")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
