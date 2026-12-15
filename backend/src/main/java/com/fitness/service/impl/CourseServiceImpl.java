package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.enums.BookingStatus;
import com.fitness.common.enums.CourseStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.ScheduleStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CourseRequest;
import com.fitness.dto.ScheduleRequest;
import com.fitness.entity.Course;
import com.fitness.entity.CourseBooking;
import com.fitness.entity.CourseSchedule;
import com.fitness.mapper.CourseBookingMapper;
import com.fitness.mapper.CourseMapper;
import com.fitness.mapper.CourseScheduleMapper;
import com.fitness.mapper.PrivateTrainingBookingMapper;
import com.fitness.mapper.SysUserMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.CourseService;
import com.fitness.vo.CourseScheduleVO;
import com.fitness.vo.CourseVO;
import com.fitness.vo.ScheduleConsumeVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理课程、排课及团课出勤统计。 */
@Service
public class CourseServiceImpl implements CourseService {
    private final CourseMapper courses;
    private final CourseScheduleMapper schedules;
    private final CourseBookingMapper bookings;
    private final SysUserMapper users;
    private final PrivateTrainingBookingMapper privateTrainings;
    private final BookingAgenda agenda;
    private final WaitlistPromoter waitlist;
    private final AuditLogService audit;
    private final BusinessTime time;

    public CourseServiceImpl(CourseMapper courses, CourseScheduleMapper schedules, CourseBookingMapper bookings,
                             SysUserMapper users, PrivateTrainingBookingMapper privateTrainings,
                             BookingAgenda agenda, WaitlistPromoter waitlist,
                             AuditLogService audit, BusinessTime time) {
        this.courses = courses;
        this.schedules = schedules;
        this.bookings = bookings;
        this.users = users;
        this.privateTrainings = privateTrainings;
        this.agenda = agenda;
        this.waitlist = waitlist;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public List<CourseVO> listCourses(String category, CourseStatus status, LoginUser operator) {
        CourseStatus visibleStatus = operator.getRole() == Role.MEMBER || operator.getRole() == Role.COACH
                ? CourseStatus.ACTIVE : status;
        return courses.selectList(Wrappers.<Course>lambdaQuery().eq(category != null, Course::getCategory, category)
                .eq(visibleStatus != null, Course::getStatus, visibleStatus).orderByAsc(Course::getId))
                .stream().map(this::toCourseView).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseVO createCourse(CourseRequest request, LoginUser operator) {
        Course course = new Course();
        course.setCreatedAt(time.now());
        course.setStatus(CourseStatus.ACTIVE);
        applyCourse(course, request);
        courses.insert(course);
        return toCourseView(course);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseVO updateCourse(long id, CourseRequest request, LoginUser operator) {
        Course course = requireCourse(id);
        applyCourse(course, request);
        courses.updateById(course);
        return toCourseView(course);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCourse(long id, LoginUser operator) {
        requireCourse(id);
        if (schedules.exists(Wrappers.<CourseSchedule>lambdaQuery().eq(CourseSchedule::getCourseId, id))) {
            courses.update(null, Wrappers.<Course>lambdaUpdate().eq(Course::getId, id)
                    .set(Course::getStatus, CourseStatus.INACTIVE).set(Course::getUpdatedAt, time.now()));
        } else {
            courses.deleteById(id);
        }
    }

    @Override
    public List<CourseScheduleVO> listSchedules(Long courseId, Long coachId, LocalDate startDate,
                                                LocalDate endDate, ScheduleStatus status) {
        BookingAgenda.requireDateRange(startDate, endDate);
        return schedules.selectList(Wrappers.<CourseSchedule>lambdaQuery()
                        .eq(courseId != null, CourseSchedule::getCourseId, courseId)
                        .eq(coachId != null, CourseSchedule::getCoachId, coachId)
                        .ge(startDate != null, CourseSchedule::getScheduleDate, startDate)
                        .le(endDate != null, CourseSchedule::getScheduleDate, endDate)
                        .eq(status != null, CourseSchedule::getStatus, status)
                        .ne(status == null, CourseSchedule::getStatus, ScheduleStatus.CANCELLED)
                        .orderByAsc(CourseSchedule::getScheduleDate, CourseSchedule::getStartTime, CourseSchedule::getId))
                .stream().map(this::toScheduleView).toList();
    }

    /** 在 SQLite 写锁内检查时段，阻止团课与私教并发占用同一教练。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseScheduleVO createSchedule(ScheduleRequest request, LoginUser operator) {
        CourseSchedule schedule = new CourseSchedule();
        schedule.setBookedCount(0);
        schedule.setStatus(ScheduleStatus.SCHEDULED);
        schedule.setCreatedAt(time.now());
        applySchedule(schedule, request);
        schedules.insert(schedule);
        return toScheduleView(schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseScheduleVO updateSchedule(long id, ScheduleRequest request, LoginUser operator) {
        CourseSchedule schedule = requireSchedule(id);
        if (schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new BusinessException("已取消的排课不能修改");
        }
        if (request.getStatus() == ScheduleStatus.CANCELLED) {
            cancelSchedule(schedule, operator);
        } else {
            applySchedule(schedule, request);
            if (schedule.getStatus() == ScheduleStatus.SCHEDULED
                    && !agenda.hasStarted(schedule.getScheduleDate(), schedule.getStartTime())) {
                waitlist.fillSeats(schedule, schedule.getUpdatedAt());
            }
            schedules.updateById(schedule);
        }
        return toScheduleView(schedule);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSchedule(long id, LoginUser operator) {
        cancelSchedule(requireSchedule(id), operator);
    }

    /** 同一事务内只更新待签到记录，以受影响行数区分本次核销和累计出勤。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleConsumeVO consumeCheckin(long id, LoginUser operator) {
        CourseSchedule schedule = requireSchedule(id);
        if (schedule.getStatus() == ScheduleStatus.CANCELLED) {
            throw new BusinessException("已取消的排课不能核销");
        }
        if (operator.getRole() == Role.COACH && !schedule.getCoachId().equals(operator.getCoachId())) {
            throw BusinessException.forbidden("无权核销其他教练的课程");
        }
        String now = time.now();
        int count = bookings.update(null, Wrappers.<CourseBooking>lambdaUpdate()
                .eq(CourseBooking::getScheduleId, id).eq(CourseBooking::getStatus, BookingStatus.BOOKED)
                .set(CourseBooking::getStatus, BookingStatus.CHECKED_IN)
                .set(CourseBooking::getCheckedInAt, now).set(CourseBooking::getUpdatedAt, now));
        if (count == 0 && schedule.getStatus() == ScheduleStatus.FINISHED) {
            throw new BusinessException("该场次暂无待消课的预约记录");
        }
        if (schedule.getStatus() == ScheduleStatus.SCHEDULED) {
            schedule.setStatus(ScheduleStatus.FINISHED);
            schedule.setUpdatedAt(now);
            schedules.updateById(schedule);
        }
        return new ScheduleConsumeVO(id, count, toScheduleView(schedule));
    }

    private void applyCourse(Course course, CourseRequest request) {
        course.setCourseName(request.getCourseName().trim());
        course.setCategory(request.getCategory().trim());
        course.setDifficulty(request.getDifficulty());
        course.setDurationMinutes(request.getDurationMinutes());
        course.setDefaultCapacity(request.getDefaultCapacity());
        course.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            course.setStatus(request.getStatus());
        }
        course.setUpdatedAt(time.now());
    }

    private void applySchedule(CourseSchedule schedule, ScheduleRequest request) {
        Course course = requireCourse(request.getCourseId());
        if (course.getStatus() != CourseStatus.ACTIVE && !course.getId().equals(schedule.getCourseId())) {
            throw new BusinessException("已下线课程不能排课");
        }
        agenda.requireTimeRange(request.getStartTime(), request.getEndTime());
        long coachId = request.getCoachId();
        String day = request.getScheduleDate().toString();
        String start = request.getStartTime().toString();
        String end = request.getEndTime().toString();
        String room = request.getRoomName().trim();
        ScheduleStatus status = request.getStatus() == null ? schedule.getStatus() : request.getStatus();
        if (status != ScheduleStatus.CANCELLED) {
            if (!request.getCoachId().equals(schedule.getCoachId()) || status == ScheduleStatus.SCHEDULED) {
                agenda.requireActiveCoach(coachId);
            }
            checkConflicts(schedule.getId(), coachId, day, start, end, room);
        }
        int capacity = request.getMaxCapacity() != null ? request.getMaxCapacity()
                : schedule.getMaxCapacity() != null ? schedule.getMaxCapacity() : course.getDefaultCapacity();
        if (capacity < schedule.getBookedCount()) {
            throw new BusinessException("本场容量不能小于已预约人数");
        }
        schedule.setCourseId(course.getId());
        schedule.setCoachId(coachId);
        schedule.setScheduleDate(day);
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        schedule.setRoomName(room);
        schedule.setMaxCapacity(capacity);
        schedule.setStatus(status);
        schedule.setUpdatedAt(time.now());
    }

    private void checkConflicts(Long id, long coachId, String day, String start, String end, String room) {
        if (schedules.coachOverlaps(id, coachId, day, start, end)
                || privateTrainings.coachOverlaps(coachId, day, start, end)) {
            throw new BusinessException("教练在该时段已有排课冲突");
        }
        if (schedules.roomOverlaps(id, room, day, start, end)) {
            throw new BusinessException("教室在该时段已有排课冲突");
        }
    }

    /** 保留已有预约历史，取消未核销的正式预约及候补。 */
    private void cancelSchedule(CourseSchedule schedule, LoginUser operator) {
        if (schedule.getStatus() == ScheduleStatus.CANCELLED || schedule.getStatus() == ScheduleStatus.FINISHED) {
            throw new BusinessException("当前排课状态不允许取消");
        }
        String now = time.now();
        int released = bookings.update(null, Wrappers.<CourseBooking>lambdaUpdate()
                .eq(CourseBooking::getScheduleId, schedule.getId()).eq(CourseBooking::getStatus, BookingStatus.BOOKED)
                .set(CourseBooking::getStatus, BookingStatus.CANCELLED).set(CourseBooking::getCancelReason, "排课取消")
                .set(CourseBooking::getUpdatedAt, now));
        bookings.update(null, Wrappers.<CourseBooking>lambdaUpdate()
                .eq(CourseBooking::getScheduleId, schedule.getId()).eq(CourseBooking::getStatus, BookingStatus.WAITLISTED)
                .set(CourseBooking::getStatus, BookingStatus.CANCELLED).set(CourseBooking::getCancelReason, "排课取消")
                .set(CourseBooking::getUpdatedAt, now));
        schedule.setBookedCount(schedule.getBookedCount() - released);
        schedule.setStatus(ScheduleStatus.CANCELLED);
        schedule.setUpdatedAt(now);
        schedules.updateById(schedule);
        audit.record(operator, "COURSE_SCHEDULE", "DELETE", "取消团课排课 " + schedule.getId());
    }

    private Course requireCourse(long id) {
        Course course = courses.selectById(id);
        if (course == null) {
            throw BusinessException.notFound("团课课程不存在");
        }
        return course;
    }

    private CourseSchedule requireSchedule(long id) {
        CourseSchedule schedule = schedules.selectById(id);
        if (schedule == null) {
            throw BusinessException.notFound("团课排课不存在");
        }
        return schedule;
    }

    private CourseVO toCourseView(Course course) {
        return new CourseVO(course.getId(), course.getCourseName(), course.getCategory(), course.getDifficulty(),
                course.getDurationMinutes(), course.getDefaultCapacity(), course.getDescription(), course.getStatus(),
                course.getCreatedAt(), course.getUpdatedAt());
    }

    private CourseScheduleVO toScheduleView(CourseSchedule schedule) {
        long checkedIn = countAttendance(schedule.getId(), BookingStatus.CHECKED_IN);
        long noShow = countAttendance(schedule.getId(), BookingStatus.NO_SHOW);
        BigDecimal rate = schedule.getBookedCount() == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(checkedIn).divide(BigDecimal.valueOf(schedule.getBookedCount()), 4, RoundingMode.HALF_UP);
        return new CourseScheduleVO(schedule.getId(), schedule.getCourseId(), schedule.getCoachId(), schedule.getRoomName(),
                schedule.getScheduleDate(), schedule.getStartTime(), schedule.getEndTime(), schedule.getMaxCapacity(),
                schedule.getBookedCount(), schedule.getStatus(), schedule.getCreatedAt(), schedule.getUpdatedAt(),
                requireCourse(schedule.getCourseId()).getCourseName(), users.findCoachName(schedule.getCoachId()),
                checkedIn, noShow, rate);
    }

    private long countAttendance(long scheduleId, BookingStatus status) {
        return bookings.selectCount(Wrappers.<CourseBooking>lambdaQuery()
                .eq(CourseBooking::getScheduleId, scheduleId).eq(CourseBooking::getStatus, status));
    }
}
