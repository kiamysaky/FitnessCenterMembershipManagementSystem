package com.fitness.dto;

import com.fitness.common.enums.BookingStatus;

/** 团课签到或缺席标记。 */
public class BookingActionRequest {
    private BookingStatus status;

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }
}
