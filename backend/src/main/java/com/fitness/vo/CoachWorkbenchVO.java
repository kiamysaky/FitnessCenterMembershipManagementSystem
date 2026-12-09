package com.fitness.vo;

import java.math.BigDecimal;
import java.util.List;

/** 教练周排班与月度授课业绩。 */
public final class CoachWorkbenchVO {
    private final Long coachId;
    private final String weekStart;
    private final String month;
    private final List<CourseScheduleVO> courseSchedules;
    private final List<PrivateTrainingVO> privateTrainings;
    private final List<MemberVO> students;
    private final Long completedGroupLessons;
    private final Long completedPrivateLessons;
    private final Long studentVisits;
    private final BigDecimal avgRating;
    private final BigDecimal monthlyAvgRating;

    public CoachWorkbenchVO(Long coachId, String weekStart, String month,
            List<CourseScheduleVO> courseSchedules, List<PrivateTrainingVO> privateTrainings,
            List<MemberVO> students, Long completedGroupLessons, Long completedPrivateLessons,
            Long studentVisits, BigDecimal avgRating, BigDecimal monthlyAvgRating) {
        this.coachId = coachId;
        this.weekStart = weekStart;
        this.month = month;
        this.courseSchedules = courseSchedules;
        this.privateTrainings = privateTrainings;
        this.students = students;
        this.completedGroupLessons = completedGroupLessons;
        this.completedPrivateLessons = completedPrivateLessons;
        this.studentVisits = studentVisits;
        this.avgRating = avgRating;
        this.monthlyAvgRating = monthlyAvgRating;
    }

    public Long getCoachId() {
        return coachId;
    }

    public String getWeekStart() {
        return weekStart;
    }

    public String getMonth() {
        return month;
    }

    public List<CourseScheduleVO> getCourseSchedules() {
        return courseSchedules;
    }

    public List<PrivateTrainingVO> getPrivateTrainings() {
        return privateTrainings;
    }

    public List<MemberVO> getStudents() {
        return students;
    }

    public Long getCompletedGroupLessons() {
        return completedGroupLessons;
    }

    public Long getCompletedPrivateLessons() {
        return completedPrivateLessons;
    }

    public Long getStudentVisits() {
        return studentVisits;
    }

    public BigDecimal getAvgRating() {
        return avgRating;
    }

    public BigDecimal getMonthlyAvgRating() {
        return monthlyAvgRating;
    }
}
