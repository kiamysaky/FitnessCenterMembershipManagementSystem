package com.fitness.vo;

import java.math.BigDecimal;

/** 当月会员、营收、在场与到期指标。 */
public final class DashboardKpiVO {
    private final long totalMembers;
    private final long newMembersThisMonth;
    private final BigDecimal revenueThisMonth;
    private final long activeInGymCount;
    private final long expiringCards;

    public DashboardKpiVO(long totalMembers, long newMembersThisMonth, BigDecimal revenueThisMonth,
            long activeInGymCount, long expiringCards) {
        this.totalMembers = totalMembers;
        this.newMembersThisMonth = newMembersThisMonth;
        this.revenueThisMonth = revenueThisMonth;
        this.activeInGymCount = activeInGymCount;
        this.expiringCards = expiringCards;
    }

    public long getTotalMembers() {
        return totalMembers;
    }

    public long getNewMembersThisMonth() {
        return newMembersThisMonth;
    }

    public BigDecimal getRevenueThisMonth() {
        return revenueThisMonth;
    }

    public long getActiveInGymCount() {
        return activeInGymCount;
    }

    public long getExpiringCards() {
        return expiringCards;
    }
}
