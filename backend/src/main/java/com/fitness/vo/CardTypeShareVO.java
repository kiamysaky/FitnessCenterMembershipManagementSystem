package com.fitness.vo;

import java.math.BigDecimal;

/** 卡种销售量和扣除退款后的营收。 */
public final class CardTypeShareVO {
    private final String name;
    private final Long value;
    private final BigDecimal revenue;

    public CardTypeShareVO(String name, Long value, BigDecimal revenue) {
        this.name = name;
        this.value = value;
        this.revenue = revenue;
    }

    public String getName() {
        return name;
    }

    public Long getValue() {
        return value;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }
}
