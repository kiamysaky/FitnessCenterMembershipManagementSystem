package com.fitness.vo;

import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PlanStatus;
import java.math.BigDecimal;

/** 卡种套餐及当前销售状态。 */
public final class CardPlanVO {
    private final Long id;
    private final String planCode;
    private final String planName;
    private final CardType cardType;
    private final BigDecimal price;
    private final Integer durationDays;
    private final Integer totalTimes;
    private final BigDecimal initialBalance;
    private final String description;
    private final PlanStatus status;
    private final String createdAt;
    private final String updatedAt;

    public CardPlanVO(Long id, String planCode, String planName, CardType cardType, BigDecimal price,
                      Integer durationDays, Integer totalTimes, BigDecimal initialBalance,
                      String description, PlanStatus status, String createdAt, String updatedAt) {
        this.id = id;
        this.planCode = planCode;
        this.planName = planName;
        this.cardType = cardType;
        this.price = price;
        this.durationDays = durationDays;
        this.totalTimes = totalTimes;
        this.initialBalance = initialBalance;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getPlanCode() {
        return planCode;
    }

    public String getPlanName() {
        return planName;
    }

    public CardType getCardType() {
        return cardType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationDays() {
        return durationDays;
    }

    public Integer getTotalTimes() {
        return totalTimes;
    }

    public BigDecimal getInitialBalance() {
        return initialBalance;
    }

    public String getDescription() {
        return description;
    }

    public PlanStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
