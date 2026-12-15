package com.fitness.vo;

/** 团课按场次汇总待签到人数，私教按单次预约提醒。 */
public record CoachPendingReminderVO(Type type, long targetId, String title, String date, String startTime,
                                     String endTime, String roomName, String status, int pendingCount) {
    public enum Type { GROUP, PRIVATE }
}
