package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.enums.CardStatus;
import com.fitness.common.enums.CardType;
import com.fitness.entity.CheckinRecord;
import com.fitness.entity.MemberCard;
import com.fitness.mapper.CheckinRecordMapper;
import com.fitness.mapper.DashboardMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.service.DashboardService;
import com.fitness.vo.CardTypeShareVO;
import com.fitness.vo.DashboardKpiVO;
import com.fitness.vo.DashboardOverviewVO;
import com.fitness.vo.DashboardPointVO;
import com.fitness.vo.DashboardTrendVO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 基于同一个 SQLite 快照生成经营看板及连续时间序列。 */
@Service
public class DashboardServiceImpl implements DashboardService {
    private static final int MONTH_COUNT = 6;
    private static final int DAY_COUNT = 30;
    private static final int EXPIRY_DAYS = 7;

    private final DashboardMapper reports;
    private final MemberProfileMapper members;
    private final MemberCardMapper cards;
    private final CheckinRecordMapper checkins;
    private final BusinessTime time;

    public DashboardServiceImpl(DashboardMapper reports, MemberProfileMapper members, MemberCardMapper cards,
                                CheckinRecordMapper checkins, BusinessTime time) {
        this.reports = reports;
        this.members = members;
        this.cards = cards;
        this.checkins = checkins;
        this.time = time;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardOverviewVO overview() {
        LocalDate today = time.today();
        YearMonth thisMonth = YearMonth.from(today);
        YearMonth firstMonth = thisMonth.minusMonths(MONTH_COUNT - 1);
        LocalDate firstDay = today.minusDays(DAY_COUNT - 1);
        String end = today.plusDays(1).toString();
        List<String> months = IntStream.range(0, MONTH_COUNT).mapToObj(i -> firstMonth.plusMonths(i).toString()).toList();
        List<String> days = IntStream.range(0, DAY_COUNT).mapToObj(i -> firstDay.plusDays(i).toString()).toList();
        String startMonth = firstMonth.atDay(1).toString();
        DashboardTrendVO revenue = trend(months, reports.revenue(startMonth, end, 7), 2);
        DashboardTrendVO newMembers = trend(months, reports.newMembers(startMonth, end, 7), 0);
        long expiring = cards.selectCount(Wrappers.<MemberCard>lambdaQuery().eq(MemberCard::getStatus, CardStatus.ACTIVE)
                .le(MemberCard::getStartDate, today.toString()).between(MemberCard::getEndDate, today.toString(),
                        today.plusDays(EXPIRY_DAYS).toString()));
        long inGym = checkins.selectCount(Wrappers.<CheckinRecord>lambdaQuery().isNull(CheckinRecord::getCheckOutTime));
        DashboardKpiVO kpi = new DashboardKpiVO(members.selectCount(null), newMembers.getData().getLast().longValueExact(),
                revenue.getData().getLast(), inGym, expiring);
        return new DashboardOverviewVO(kpi, revenue, newMembers,
                trend(days, reports.revenue(firstDay.toString(), end, 10), 2),
                trend(days, reports.newMembers(firstDay.toString(), end, 10), 0),
                shares(), reports.popularCourses(), reports.coachRanking(thisMonth.atDay(1).toString(), end));
    }

    private DashboardTrendVO trend(List<String> labels, List<DashboardPointVO> rows, int scale) {
        Map<String, Long> values = rows.stream().collect(Collectors.toMap(DashboardPointVO::getName, DashboardPointVO::getValue));
        return new DashboardTrendVO(labels,
                labels.stream().map(label -> BigDecimal.valueOf(values.getOrDefault(label, 0L), scale)).toList());
    }

    private List<CardTypeShareVO> shares() {
        Map<String, CardTypeShareVO> rows = reports.cardSharesInCents().stream().filter(row -> row.getName() != null)
                .collect(Collectors.toMap(CardTypeShareVO::getName, Function.identity()));
        return Arrays.stream(CardType.values()).map(type -> {
            CardTypeShareVO row = rows.get(type.name());
            return row == null ? new CardTypeShareVO(type.name(), 0L, BigDecimal.ZERO.setScale(2))
                    : new CardTypeShareVO(type.name(), row.getValue(), row.getRevenue().movePointLeft(2));
        }).toList();
    }
}
