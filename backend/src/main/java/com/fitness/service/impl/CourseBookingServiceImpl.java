package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.BookingStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.ScheduleStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.BookCourseRequest;
import com.fitness.dto.PageRequest;
import com.fitness.entity.CourseBooking;
import com.fitness.entity.CourseSchedule;
import com.fitness.mapper.CourseBookingMapper;
import com.fitness.mapper.CourseScheduleMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.service.CourseBookingService;
import com.fitness.vo.CourseBookingVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 处理团课预约、候补和签到核销。 */
@Service
public class CourseBookingServiceImpl implements CourseBookingService {
    private final CourseBookingMapper bookings;
    private final CourseScheduleMapper schedules;
    private final MemberCardMapper cards;
    private final MemberAccess access;
    private final MemberEligibility eligibility;
    private final BookingAgenda agenda;
    private final WaitlistPromoter waitlist;
    private final BusinessTime time;

    public CourseBookingServiceImpl(CourseBookingMapper bookings, CourseScheduleMapper schedules, MemberCardMapper cards,
                                    MemberAccess access, MemberEligibility eligibility, BookingAgenda agenda,
                                    WaitlistPromoter waitlist, BusinessTime time) {
        this.bookings = bookings;
        this.schedules = schedules;
        this.cards = cards;
        this.access = access;
        this.eligibility = eligibility;
        this.agenda = agenda;
        this.waitlist = waitlist;
        this.time = time;
    }

    @Override
    public PageResult<CourseBookingVO> list(Long scheduleId, Long memberId, BookingStatus status,
                                            PageRequest page, LoginUser operator) {
        Long coachId = operator.getRole() == Role.COACH ? access.requireCoachId(operator) : null;
        Long owner = coachId == null ? access.scopeMember(memberId, operator) : memberId;
        if (coachId != null && scheduleId != null) {
            requireScheduleOwner(requireSchedule(scheduleId), operator);
        }
        return PageQueries.fetch(bookings, Wrappers.<CourseBooking>lambdaQuery()
                .eq(scheduleId != null, CourseBooking::getScheduleId, scheduleId)
                .eq(owner != null, CourseBooking::getMemberId, owner)
                .eq(status != null, CourseBooking::getStatus, status)
                .apply(coachId != null, "schedule_id IN (SELECT id FROM course_schedule WHERE coach_id = {0})", coachId)
                .orderByDesc(CourseBooking::getId), page,
                booking -> toView(booking, requireSchedule(booking.getScheduleId())));
    }

    /** 原子更新预约记录与订座计数，满员时按请求决定是否候补。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseBookingVO bookCourse(BookCourseRequest request, LoginUser operator) {
        Long memberId = access.scopeMember(request.getMemberId(), operator);
        if (memberId == null) {
            throw new BusinessException("会员编号不能为空");
        }
        CourseSchedule schedule = requireSchedule(request.getScheduleId());
        requireUpcoming(schedule);
        eligibility.requireActive(memberId);
        if (!cards.exists(eligibility.usableCards(memberId, null, time.today()))) {
            throw new BusinessException("暂无有效未冻结会员卡");
        }
        if (bookings.exists(Wrappers.<CourseBooking>lambdaQuery().eq(CourseBooking::getScheduleId, schedule.getId())
                .eq(CourseBooking::getMemberId, memberId).ne(CourseBooking::getStatus, BookingStatus.CANCELLED))) {
            throw new BusinessException("您已预约过该课程");
        }

        boolean full = schedule.getBookedCount() >= schedule.getMaxCapacity();
        if (full && !request.getAllowWaitlist()) {
            throw new BusinessException("课程名额已满");
        }
        String now = time.now();
        CourseBooking booking = new CourseBooking();
        booking.setScheduleId(schedule.getId());
        booking.setMemberId(memberId);
        booking.setStatus(full ? BookingStatus.WAITLISTED : BookingStatus.BOOKED);
        booking.setBookedAt(now);
        booking.setUpdatedAt(now);
        bookings.insert(booking);
        if (!full) {
            schedule.setBookedCount(schedule.getBookedCount() + 1);
            schedule.setUpdatedAt(now);
            schedules.updateById(schedule);
        }
        return toView(booking, schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseBookingVO cancelBooking(long id, String reason, LoginUser operator) {
        CourseBooking booking = requireBooking(id);
        access.requireVisible(booking.getMemberId(), operator);
        BookingStatus previous = booking.getStatus();
        if (previous != BookingStatus.BOOKED && previous != BookingStatus.WAITLISTED) {
            throw new BusinessException("当前团课预约状态不允许取消");
        }
        CourseSchedule schedule = requireSchedule(booking.getScheduleId());
        requireUpcoming(schedule);
        String now = time.now();
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelReason(reason);
        booking.setUpdatedAt(now);
        bookings.updateById(booking);
        if (previous == BookingStatus.BOOKED) {
            schedule.setBookedCount(schedule.getBookedCount() - 1);
            waitlist.fillSeats(schedule, now);
            schedule.setUpdatedAt(now);
            schedules.updateById(schedule);
        }
        return toView(booking, schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseBookingVO checkInBooking(long id, BookingStatus status, LoginUser operator) {
        CourseBooking booking = requireBooking(id);
        CourseSchedule schedule = requireSchedule(booking.getScheduleId());
        requireScheduleOwner(schedule, operator);
        if (booking.getStatus() != BookingStatus.BOOKED || schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new BusinessException("只有已预约的学员可以签到或标记缺席");
        }
        if (status != BookingStatus.CHECKED_IN && status != BookingStatus.NO_SHOW) {
            throw new BusinessException("仅支持团课签到或缺席标记");
        }
        String now = time.now();
        booking.setStatus(status);
        booking.setUpdatedAt(now);
        if (status == BookingStatus.CHECKED_IN) {
            booking.setCheckedInAt(now);
        }
        bookings.updateById(booking);
        return toView(booking, schedule);
    }

    private void requireScheduleOwner(CourseSchedule schedule, LoginUser operator) {
        if (operator.getRole() == Role.COACH && schedule.getCoachId() != access.requireCoachId(operator)) {
            throw BusinessException.forbidden("无权管理其他教练的团课预约");
        }
    }

    private void requireUpcoming(CourseSchedule schedule) {
        if (schedule.getStatus() != ScheduleStatus.SCHEDULED
                || agenda.hasStarted(schedule.getScheduleDate(), schedule.getStartTime())) {
            throw new BusinessException("该场次已开始或不可预约和取消");
        }
    }

    private CourseSchedule requireSchedule(long id) {
        CourseSchedule schedule = schedules.selectById(id);
        if (schedule == null) {
            throw BusinessException.notFound("团课排课不存在");
        }
        return schedule;
    }

    private CourseBooking requireBooking(long id) {
        CourseBooking booking = bookings.selectById(id);
        if (booking == null) {
            throw BusinessException.notFound("团课预约不存在");
        }
        return booking;
    }

    private CourseBookingVO toView(CourseBooking booking, CourseSchedule schedule) {
        return new CourseBookingVO(booking.getId(), booking.getScheduleId(), booking.getMemberId(), booking.getStatus(),
                booking.getBookedAt(), booking.getCheckedInAt(), booking.getCancelReason(), booking.getUpdatedAt(),
                schedule.getBookedCount());
    }
}
