package com.fitness.vo;

import com.fitness.common.enums.CardStatus;
import com.fitness.common.enums.CardType;
import java.math.BigDecimal;

/** 会员卡信息与当前权益。 */
public final class MemberCardVO {
    private final Long id;
    private final String cardNo;
    private final Long memberId;
    private final Long planId;
    private final CardType cardType;
    private final String startDate;
    private final String endDate;
    private final Integer totalTimes;
    private final Integer remainingTimes;
    private final BigDecimal balance;
    private final CardStatus status;
    private final String frozenAt;
    private final String remark;
    private final String createdAt;
    private final String updatedAt;
    private final String planName;

    public MemberCardVO(Long id, String cardNo, Long memberId, Long planId, CardType cardType,
                        String startDate, String endDate, Integer totalTimes, Integer remainingTimes,
                        BigDecimal balance, CardStatus status, String frozenAt, String remark,
                        String createdAt, String updatedAt, String planName) {
        this.id = id;
        this.cardNo = cardNo;
        this.memberId = memberId;
        this.planId = planId;
        this.cardType = cardType;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalTimes = totalTimes;
        this.remainingTimes = remainingTimes;
        this.balance = balance;
        this.status = status;
        this.frozenAt = frozenAt;
        this.remark = remark;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.planName = planName;
    }

    public Long getId() {
        return id;
    }

    public String getCardNo() {
        return cardNo;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getPlanId() {
        return planId;
    }

    public CardType getCardType() {
        return cardType;
    }

    public String getStartDate() {
        return startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public Integer getTotalTimes() {
        return totalTimes;
    }

    public Integer getRemainingTimes() {
        return remainingTimes;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public CardStatus getStatus() {
        return status;
    }

    public String getFrozenAt() {
        return frozenAt;
    }

    public String getRemark() {
        return remark;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public String getPlanName() {
        return planName;
    }
}
