package com.fitness.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 私教完成核销时的训练备注。 */
public class TrainingCompleteRequest {
    @NotBlank(message = "训练备注不能为空")
    @Size(max = 1000, message = "训练备注长度不能超过 1000 个字符")
    private String coachRemark;

    public String getCoachRemark() {
        return coachRemark;
    }

    public void setCoachRemark(String coachRemark) {
        this.coachRemark = coachRemark;
    }
}
