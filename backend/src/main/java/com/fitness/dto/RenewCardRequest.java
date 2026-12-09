package com.fitness.dto;

import com.fitness.common.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public class RenewCardRequest {
    @Positive(message = "套餐 ID 必须大于 0")
    private Long planId;

    @DecimalMin(value = "0.01", message = "充值金额至少为 0.01 元")
    @Digits(integer = 8, fraction = 2, message = "金额最多 8 位整数和 2 位小数")
    private BigDecimal amount;

    @NotNull(message = "支付方式不能为空")
    private PaymentMethod paymentMethod;

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
