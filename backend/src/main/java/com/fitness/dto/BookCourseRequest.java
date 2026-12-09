package com.fitness.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** 团课预约与候补选项。 */
public class BookCourseRequest {
    @NotNull(message = "排课编号不能为空")
    @Positive(message = "排课编号必须大于 0")
    private Long scheduleId;

    @Positive(message = "会员编号必须大于 0")
    private Long memberId;

    private boolean allowWaitlist;

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public boolean getAllowWaitlist() {
        return allowWaitlist;
    }

    public void setAllowWaitlist(boolean allowWaitlist) {
        this.allowWaitlist = allowWaitlist;
    }
}
