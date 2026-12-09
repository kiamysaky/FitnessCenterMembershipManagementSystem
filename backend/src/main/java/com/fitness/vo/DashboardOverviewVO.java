package com.fitness.vo;

import java.util.List;

/** 经营指标卡及 ECharts 图表数据。 */
public final class DashboardOverviewVO {
    private final DashboardKpiVO kpi;
    private final DashboardTrendVO revenueTrend;
    private final DashboardTrendVO newMemberTrend;
    private final DashboardTrendVO dailyRevenueTrend;
    private final DashboardTrendVO dailyNewMemberTrend;
    private final List<CardTypeShareVO> cardTypeDistribution;
    private final List<DashboardPointVO> popularCourses;
    private final List<CoachRankVO> coachRanking;

    public DashboardOverviewVO(DashboardKpiVO kpi, DashboardTrendVO revenueTrend,
            DashboardTrendVO newMemberTrend, DashboardTrendVO dailyRevenueTrend,
            DashboardTrendVO dailyNewMemberTrend, List<CardTypeShareVO> cardTypeDistribution,
            List<DashboardPointVO> popularCourses, List<CoachRankVO> coachRanking) {
        this.kpi = kpi;
        this.revenueTrend = revenueTrend;
        this.newMemberTrend = newMemberTrend;
        this.dailyRevenueTrend = dailyRevenueTrend;
        this.dailyNewMemberTrend = dailyNewMemberTrend;
        this.cardTypeDistribution = cardTypeDistribution;
        this.popularCourses = popularCourses;
        this.coachRanking = coachRanking;
    }

    public DashboardKpiVO getKpi() {
        return kpi;
    }

    public DashboardTrendVO getRevenueTrend() {
        return revenueTrend;
    }

    public DashboardTrendVO getNewMemberTrend() {
        return newMemberTrend;
    }

    public DashboardTrendVO getDailyRevenueTrend() {
        return dailyRevenueTrend;
    }

    public DashboardTrendVO getDailyNewMemberTrend() {
        return dailyNewMemberTrend;
    }

    public List<CardTypeShareVO> getCardTypeDistribution() {
        return cardTypeDistribution;
    }

    public List<DashboardPointVO> getPopularCourses() {
        return popularCourses;
    }

    public List<CoachRankVO> getCoachRanking() {
        return coachRanking;
    }
}
