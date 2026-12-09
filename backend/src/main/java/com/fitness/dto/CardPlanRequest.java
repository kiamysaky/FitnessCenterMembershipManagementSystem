package com.fitness.dto;

import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PlanStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class CardPlanRequest {
    @NotBlank(message = "套餐编码不能为空")
    @Size(max = 40, message = "长度不能超过 40 个字符")
    private String planCode;

    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 80, message = "长度不能超过 80 个字符")
    private String planName;

    @NotNull(message = "卡型不能为空")
    private CardType cardType;

    @NotNull(message = "套餐售价不能为空")
    @DecimalMin(value = "0.01", message = "套餐售价至少为 0.01 元")
    @Digits(integer = 8, fraction = 2, message = "金额最多 8 位整数和 2 位小数")
    private BigDecimal price;

    @NotNull(message = "有效天数不能为空")
    @PositiveOrZero(message = "有效天数不得为负数")
    private Integer durationDays = 0;

    @NotNull(message = "套餐次数不能为空")
    @PositiveOrZero(message = "套餐次数不得为负数")
    private Integer totalTimes = 0;

    @NotNull(message = "初始余额不能为空")
    @PositiveOrZero(message = "初始余额不得为负数")
    @Digits(integer = 8, fraction = 2, message = "金额最多 8 位整数和 2 位小数")
    private BigDecimal initialBalance = BigDecimal.ZERO;

    @Size(max = 500, message = "长度不能超过 500 个字符")
    private String description;

    private PlanStatus status;

    public String getPlanCode() {
        return planCode;
    }

    public void setPlanCode(String planCode) {
        this.planCode = planCode;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public CardType getCardType() {
        return cardType;
    }

    public void setCardType(CardType cardType) {
        this.cardType = cardType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getDurationDays() {
        return durationDays;
    }

    public void setDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
    }

    public Integer getTotalTimes() {
        return totalTimes;
    }

    public void setTotalTimes(Integer totalTimes) {
        this.totalTimes = totalTimes;
    }

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public void setInitialBalance(BigDecimal initialBalance) {
        this.initialBalance = initialBalance;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PlanStatus getStatus() {
        return status;
    }

    public void setStatus(PlanStatus status) {
        this.status = status;
    }
}
