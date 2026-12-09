package com.fitness.vo;

import com.fitness.common.enums.CoachStatus;
import java.math.BigDecimal;

/** 教练档案。 */
public final class CoachVO {
    private final Long id;
    private final Long userId;
    private final String coachNo;
    private final String specialty;
    private final String certification;
    private final BigDecimal hourlyRate;
    private final String bio;
    private final BigDecimal avgRating;
    private final CoachStatus status;
    private final String createdAt;
    private final String updatedAt;
    private final String realName;

    public CoachVO(Long id, Long userId, String coachNo, String specialty, String certification,
            BigDecimal hourlyRate, String bio, BigDecimal avgRating, CoachStatus status, String createdAt,
            String updatedAt, String realName) {
        this.id = id;
        this.userId = userId;
        this.coachNo = coachNo;
        this.specialty = specialty;
        this.certification = certification;
        this.hourlyRate = hourlyRate;
        this.bio = bio;
        this.avgRating = avgRating;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.realName = realName;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getCoachNo() {
        return coachNo;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getCertification() {
        return certification;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public String getBio() {
        return bio;
    }

    public BigDecimal getAvgRating() {
        return avgRating;
    }

    public CoachStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public String getRealName() {
        return realName;
    }
}
