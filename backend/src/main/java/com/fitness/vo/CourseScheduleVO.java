package com.fitness.vo;

import com.fitness.common.enums.ScheduleStatus;
import java.math.BigDecimal;

/** 团课场次及容量。 */
public final class CourseScheduleVO {
    private final Long id;
    private final Long courseId;
    private final Long coachId;
    private final String roomName;
    private final String scheduleDate;
    private final String startTime;
    private final String endTime;
    private final Integer maxCapacity;
    private final Integer bookedCount;
    private final ScheduleStatus status;
    private final String createdAt;
    private final String updatedAt;
    private final String courseName;
    private final String coachName;
    private final Long checkedInCount;
    private final Long noShowCount;
    private final BigDecimal attendanceRate;

    public CourseScheduleVO(Long id, Long courseId, Long coachId, String roomName, String scheduleDate,
            String startTime, String endTime, Integer maxCapacity, Integer bookedCount, ScheduleStatus status,
            String createdAt, String updatedAt, String courseName, String coachName, Long checkedInCount,
            Long noShowCount, BigDecimal attendanceRate) {
        this.id = id;
        this.courseId = courseId;
        this.coachId = coachId;
        this.roomName = roomName;
        this.scheduleDate = scheduleDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.maxCapacity = maxCapacity;
        this.bookedCount = bookedCount;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.courseName = courseName;
        this.coachName = coachName;
        this.checkedInCount = checkedInCount;
        this.noShowCount = noShowCount;
        this.attendanceRate = attendanceRate;
    }

    public Long getId() {
        return id;
    }

    public Long getCourseId() {
        return courseId;
    }

    public Long getCoachId() {
        return coachId;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getScheduleDate() {
        return scheduleDate;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public Integer getMaxCapacity() {
        return maxCapacity;
    }

    public Integer getBookedCount() {
        return bookedCount;
    }

    public ScheduleStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getCoachName() {
        return coachName;
    }

    public Long getCheckedInCount() {
        return checkedInCount;
    }

    public Long getNoShowCount() {
        return noShowCount;
    }

    public BigDecimal getAttendanceRate() {
        return attendanceRate;
    }
}
