package com.fitness.vo;

import com.fitness.common.enums.BookingStatus;

/** 团课预约及候补记录。 */
public final class CourseBookingVO {
    private final Long id;
    private final Long scheduleId;
    private final Long memberId;
    private final BookingStatus status;
    private final String bookedAt;
    private final String checkedInAt;
    private final String cancelReason;
    private final String updatedAt;
    private final Integer bookedCount;

    public CourseBookingVO(Long id, Long scheduleId, Long memberId, BookingStatus status, String bookedAt,
            String checkedInAt, String cancelReason, String updatedAt, Integer bookedCount) {
        this.id = id;
        this.scheduleId = scheduleId;
        this.memberId = memberId;
        this.status = status;
        this.bookedAt = bookedAt;
        this.checkedInAt = checkedInAt;
        this.cancelReason = cancelReason;
        this.updatedAt = updatedAt;
        this.bookedCount = bookedCount;
    }

    public Long getId() {
        return id;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getBookedAt() {
        return bookedAt;
    }

    public String getCheckedInAt() {
        return checkedInAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public Integer getBookedCount() {
        return bookedCount;
    }
}
