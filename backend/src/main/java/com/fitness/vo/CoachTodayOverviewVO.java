package com.fitness.vo;

import java.util.List;

/** 场馆当日排课与不限日期的待办提醒。 */
public record CoachTodayOverviewVO(String date, CoachProfileVO coach, int todayGroupCount, int todayPrivateCount,
                                   int todayTotalCourses, int pendingConsumeCount, List<CourseScheduleVO> todaySchedules,
                                   List<PrivateTrainingVO> todayPrivateTrainings, List<CoachPendingReminderVO> pendingReminders) {
}
