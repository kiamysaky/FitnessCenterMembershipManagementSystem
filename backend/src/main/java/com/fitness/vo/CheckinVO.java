package com.fitness.vo;

import com.fitness.common.enums.CheckinStatus;

/** 会员入场与离场记录。 */
public final class CheckinVO {
    private final Long id;
    private final Long memberId;
    private final Long cardId;
    private final String checkInTime;
    private final String checkOutTime;
    private final Long durationMinutes;
    private final CheckinStatus status;
    private final Long operatorId;
    private final String remark;
    private final Long activeInGymCount;
    private final Integer remainingTimes;
    private final Long remainingDays;

    public CheckinVO(Long id, Long memberId, Long cardId, String checkInTime, String checkOutTime,
            Long durationMinutes, CheckinStatus status, Long operatorId, String remark, Long activeInGymCount,
            Integer remainingTimes, Long remainingDays) {
        this.id = id;
        this.memberId = memberId;
        this.cardId = cardId;
        this.checkInTime = checkInTime;
        this.checkOutTime = checkOutTime;
        this.durationMinutes = durationMinutes;
        this.status = status;
        this.operatorId = operatorId;
        this.remark = remark;
        this.activeInGymCount = activeInGymCount;
        this.remainingTimes = remainingTimes;
        this.remainingDays = remainingDays;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getCardId() {
        return cardId;
    }

    public String getCheckInTime() {
        return checkInTime;
    }

    public String getCheckOutTime() {
        return checkOutTime;
    }

    public Long getDurationMinutes() {
        return durationMinutes;
    }

    public CheckinStatus getStatus() {
        return status;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public String getRemark() {
        return remark;
    }

    public Long getActiveInGymCount() {
        return activeInGymCount;
    }

    public Integer getRemainingTimes() {
        return remainingTimes;
    }

    public Long getRemainingDays() {
        return remainingDays;
    }
}
