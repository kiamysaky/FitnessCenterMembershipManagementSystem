package com.fitness.vo;

/** 图表名称及统计值。 */
public final class DashboardPointVO {
    private final String name;
    private final Long value;

    public DashboardPointVO(String name, Long value) {
        this.name = name;
        this.value = value;
    }

    public String getName() {
        return name;
    }

    public Long getValue() {
        return value;
    }
}
