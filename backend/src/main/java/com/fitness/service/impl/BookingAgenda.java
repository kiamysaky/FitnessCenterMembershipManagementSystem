package com.fitness.service.impl;

import com.fitness.common.BusinessTime;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.CoachStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.entity.CoachProfile;
import com.fitness.mapper.CoachProfileMapper;
import com.fitness.mapper.SysUserMapper;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

/** 统一团课与私教的时间边界、预约时段和教练在职规则。 */
@Component
class BookingAgenda {
    private final CoachProfileMapper coaches;
    private final SysUserMapper users;
    private final BusinessTime time;

    BookingAgenda(CoachProfileMapper coaches, SysUserMapper users, BusinessTime time) {
        this.coaches = coaches;
        this.users = users;
        this.time = time;
    }

    void requireActiveCoach(long coachId) {
        CoachProfile coach = coaches.selectById(coachId);
        if (coach == null) {
            throw BusinessException.notFound("教练档案不存在");
        }
        if (coach.getStatus() != CoachStatus.ACTIVE
                || users.selectById(coach.getUserId()).getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("该教练当前不可排课或预约");
        }
    }

    void requireTimeRange(LocalTime start, LocalTime end) {
        if (start.getNano() != 0 || end.getNano() != 0 || !start.isBefore(end)) {
            throw new BusinessException("结束时间必须晚于开始时间，起止时间最多精确到秒");
        }
    }

    boolean hasStarted(String day, String start) {
        return !LocalDate.parse(day).atTime(LocalTime.parse(start))
                .isAfter(OffsetDateTime.parse(time.now()).toLocalDateTime());
    }

    static void requireDateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new BusinessException("结束日期不得早于开始日期");
        }
    }
}
