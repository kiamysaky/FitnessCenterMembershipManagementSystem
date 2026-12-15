package com.fitness.vo;

import com.fitness.common.enums.Gender;

/** 学员主卡、有效私教课包余次及在本教练处完成的课程数。 */
public record CoachStudentSummaryVO(long memberId, String memberNo, String realName, String phone, Gender gender,
                                    String levelName, String primaryCardNo, String primaryPlanName,
                                    long remainingPrivateLessons, long completedLessonsCount) {
}
