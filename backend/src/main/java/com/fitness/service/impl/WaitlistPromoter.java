package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.enums.BookingStatus;
import com.fitness.entity.CourseBooking;
import com.fitness.entity.CourseSchedule;
import com.fitness.mapper.CourseBookingMapper;
import com.fitness.mapper.MemberProfileMapper;
import java.util.List;
import org.springframework.stereotype.Component;

/** 在排课或预约事务内按候补顺序填补空位。 */
@Component
class WaitlistPromoter {
    private final CourseBookingMapper bookings;
    private final MemberProfileMapper members;
    private final NotificationWriter notifications;

    WaitlistPromoter(CourseBookingMapper bookings, MemberProfileMapper members, NotificationWriter notifications) {
        this.bookings = bookings;
        this.members = members;
        this.notifications = notifications;
    }

    void fillSeats(CourseSchedule schedule, String now) {
        int vacancies = schedule.getMaxCapacity() - schedule.getBookedCount();
        if (vacancies <= 0) {
            return;
        }
        List<CourseBooking> waiting = bookings.selectList(Wrappers.<CourseBooking>lambdaQuery()
                .eq(CourseBooking::getScheduleId, schedule.getId()).eq(CourseBooking::getStatus, BookingStatus.WAITLISTED)
                .orderByAsc(CourseBooking::getBookedAt, CourseBooking::getId).last("LIMIT " + vacancies));
        for (CourseBooking entry : waiting) {
            entry.setStatus(BookingStatus.BOOKED);
            entry.setUpdatedAt(now);
            bookings.updateById(entry);
            notifications.send(members.selectById(entry.getMemberId()).getUserId(), "COURSE_WAITLIST",
                    "团课候补转正", "您候补的 " + schedule.getScheduleDate() + " " + schedule.getStartTime()
                            + " 团课已预约成功，请按时参加。");
        }
        schedule.setBookedCount(schedule.getBookedCount() + waiting.size());
    }
}
