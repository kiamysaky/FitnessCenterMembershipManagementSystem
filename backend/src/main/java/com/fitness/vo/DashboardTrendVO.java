package com.fitness.vo;

import java.math.BigDecimal;
import java.util.List;

/** 图表横轴标签及对应序列。 */
public final class DashboardTrendVO {
    private final List<String> labels;
    private final List<BigDecimal> data;

    public DashboardTrendVO(List<String> labels, List<BigDecimal> data) {
        this.labels = labels;
        this.data = data;
    }

    public List<String> getLabels() {
        return labels;
    }

    public List<BigDecimal> getData() {
        return data;
    }
}
