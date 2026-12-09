package com.fitness.vo;

import com.fitness.common.enums.CardAlertType;
import com.fitness.common.enums.CardType;
import java.math.BigDecimal;
import java.util.List;

/** 同一会员卡可同时命中多种预警。 */
public final class CardAlertVO {
    private final Long cardId;
    private final String cardNo;
    private final Long memberId;
    private final CardType cardType;
    private final String endDate;
    private final Long remainingDays;
    private final Integer remainingTimes;
    private final BigDecimal balance;
    private final List<CardAlertType> alertTypes;

    public CardAlertVO(Long cardId, String cardNo, Long memberId, CardType cardType, String endDate,
                       Long remainingDays, Integer remainingTimes, BigDecimal balance,
                       List<CardAlertType> alertTypes) {
        this.cardId = cardId;
        this.cardNo = cardNo;
        this.memberId = memberId;
        this.cardType = cardType;
        this.endDate = endDate;
        this.remainingDays = remainingDays;
        this.remainingTimes = remainingTimes;
        this.balance = balance;
        this.alertTypes = List.copyOf(alertTypes);
    }

    public Long getCardId() {
        return cardId;
    }

    public String getCardNo() {
        return cardNo;
    }

    public Long getMemberId() {
        return memberId;
    }

    public CardType getCardType() {
        return cardType;
    }

    public String getEndDate() {
        return endDate;
    }

    public Long getRemainingDays() {
        return remainingDays;
    }

    public Integer getRemainingTimes() {
        return remainingTimes;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public List<CardAlertType> getAlertTypes() {
        return alertTypes;
    }
}
