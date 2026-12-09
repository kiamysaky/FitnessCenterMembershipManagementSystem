package com.fitness.vo;

import java.math.BigDecimal;

/** 体测历史中的单次测量。 */
public final class BodyMetricVO {
    private final Long id;
    private final Long memberId;
    private final Long coachId;
    private final String recordDate;
    private final BigDecimal heightCm;
    private final BigDecimal weightKg;
    private final BigDecimal bmi;
    private final BigDecimal bodyFatRate;
    private final BigDecimal muscleMassKg;
    private final Integer basalMetabolism;
    private final String remark;
    private final String createdAt;

    public BodyMetricVO(Long id, Long memberId, Long coachId, String recordDate, BigDecimal heightCm,
                        BigDecimal weightKg, BigDecimal bmi, BigDecimal bodyFatRate,
                        BigDecimal muscleMassKg, Integer basalMetabolism, String remark, String createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.coachId = coachId;
        this.recordDate = recordDate;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.bmi = bmi;
        this.bodyFatRate = bodyFatRate;
        this.muscleMassKg = muscleMassKg;
        this.basalMetabolism = basalMetabolism;
        this.remark = remark;
        this.createdAt = createdAt;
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

    public String getRecordDate() {
        return recordDate;
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public BigDecimal getBmi() {
        return bmi;
    }

    public BigDecimal getBodyFatRate() {
        return bodyFatRate;
    }

    public BigDecimal getMuscleMassKg() {
        return muscleMassKg;
    }

    public Integer getBasalMetabolism() {
        return basalMetabolism;
    }

    public String getRemark() {
        return remark;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
