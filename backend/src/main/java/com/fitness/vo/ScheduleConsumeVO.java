package com.fitness.vo;

/** 本次团课核销人数与更新后的场次出勤统计。 */
public record ScheduleConsumeVO(long scheduleId, int checkedInCount, CourseScheduleVO schedule) {
}
