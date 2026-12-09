package com.fitness.vo;

import java.math.BigDecimal;

/** 教练名称、实际课时及完成节数。 */
public final class CoachRankVO {
    private final String name;
    private final BigDecimal value;
    private final Long completedLessons;

    public CoachRankVO(String name, BigDecimal value, Long completedLessons) {
        this.name = name;
        this.value = value;
        this.completedLessons = completedLessons;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getValue() {
        return value;
    }

    public Long getCompletedLessons() {
        return completedLessons;
    }
}
