package com.fitness.vo;

import com.fitness.common.enums.TrainingStatus;

/** 私教课时预约与课后评价。 */
public final class PrivateTrainingVO {
    private final Long id;
    private final Long memberId;
    private final Long coachId;
    private final Long cardId;
    private final String trainingDate;
    private final String startTime;
    private final String endTime;
    private final TrainingStatus status;
    private final String trainingGoal;
    private final String coachRemark;
    private final Integer rating;
    private final String reviewComment;
    private final String createdAt;
    private final String updatedAt;

    public PrivateTrainingVO(Long id, Long memberId, Long coachId, Long cardId, String trainingDate,
            String startTime, String endTime, TrainingStatus status, String trainingGoal, String coachRemark,
            Integer rating, String reviewComment, String createdAt, String updatedAt) {
        this.id = id;
        this.memberId = memberId;
        this.coachId = coachId;
        this.cardId = cardId;
        this.trainingDate = trainingDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.trainingGoal = trainingGoal;
        this.coachRemark = coachRemark;
        this.rating = rating;
        this.reviewComment = reviewComment;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getCoachId() {
        return coachId;
    }

    public Long getCardId() {
        return cardId;
    }

    public String getTrainingDate() {
        return trainingDate;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public TrainingStatus getStatus() {
        return status;
    }

    public String getTrainingGoal() {
        return trainingGoal;
    }

    public String getCoachRemark() {
        return coachRemark;
    }

    public Integer getRating() {
        return rating;
    }

    public String getReviewComment() {
        return reviewComment;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
