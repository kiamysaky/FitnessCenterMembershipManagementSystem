package com.fitness.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public class BodyMetricRequest {
    @Positive(message = "教练 ID 必须大于 0")
    private Long coachId;

    @NotNull(message = "体测日期不能为空")
    @PastOrPresent(message = "体测日期不能晚于今天")
    private LocalDate recordDate;

    @NotNull(message = "身高不能为空")
    @DecimalMin(value = "30", message = "身高不得低于 30 cm")
    @DecimalMax(value = "300", message = "身高不得超过 300 cm")
    @Digits(integer = 3, fraction = 1, message = "身高最多保留一位小数")
    private BigDecimal heightCm;

    @NotNull(message = "体重不能为空")
    @DecimalMin(value = "1", message = "体重不得低于 1 kg")
    @DecimalMax(value = "500", message = "体重不得超过 500 kg")
    @Digits(integer = 3, fraction = 1, message = "体重最多保留一位小数")
    private BigDecimal weightKg;

    @DecimalMin(value = "0", message = "体脂率不得为负数")
    @DecimalMax(value = "100", message = "体脂率不得超过 100%")
    @Digits(integer = 3, fraction = 1, message = "体脂率最多保留一位小数")
    private BigDecimal bodyFatRate;

    @PositiveOrZero(message = "肌肉量不得为负数")
    @Digits(integer = 4, fraction = 1, message = "肌肉量最多 4 位整数和 1 位小数")
    private BigDecimal muscleMassKg;

    @Positive(message = "基础代谢必须大于 0")
    private Integer basalMetabolism;

    @Size(max = 500, message = "长度不能超过 500 个字符")
    private String remark;

    public Long getCoachId() {
        return coachId;
    }

    public void setCoachId(Long coachId) {
        this.coachId = coachId;
    }

    public LocalDate getRecordDate() {
        return recordDate;
    }

    public void setRecordDate(LocalDate recordDate) {
        this.recordDate = recordDate;
    }

    public BigDecimal getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(BigDecimal heightCm) {
        this.heightCm = heightCm;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(BigDecimal weightKg) {
        this.weightKg = weightKg;
    }

    public BigDecimal getBodyFatRate() {
        return bodyFatRate;
    }

    public void setBodyFatRate(BigDecimal bodyFatRate) {
        this.bodyFatRate = bodyFatRate;
    }

    public BigDecimal getMuscleMassKg() {
        return muscleMassKg;
    }

    public void setMuscleMassKg(BigDecimal muscleMassKg) {
        this.muscleMassKg = muscleMassKg;
    }

    public Integer getBasalMetabolism() {
        return basalMetabolism;
    }

    public void setBasalMetabolism(Integer basalMetabolism) {
        this.basalMetabolism = basalMetabolism;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
