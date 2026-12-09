package com.fitness.dto;

import com.fitness.common.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class OpenCardRequest {
    @NotNull(message = "会员 ID 不能为空")
    @Positive(message = "会员 ID 必须大于 0")
    private Long memberId;

    @NotNull(message = "套餐 ID 不能为空")
    @Positive(message = "套餐 ID 必须大于 0")
    private Long planId;

    @NotNull(message = "支付方式不能为空")
    private PaymentMethod paymentMethod;

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
