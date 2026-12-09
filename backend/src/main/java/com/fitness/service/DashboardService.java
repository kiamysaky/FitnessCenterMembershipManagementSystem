package com.fitness.service;

import com.fitness.vo.DashboardOverviewVO;

public interface DashboardService {
    /** 生成经营指标、趋势、卡种占比和排行。 */
    DashboardOverviewVO overview();
}
