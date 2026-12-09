package com.fitness.vo;

import com.fitness.common.enums.CourseDifficulty;
import com.fitness.common.enums.CourseStatus;

/** 团课课程库条目。 */
public final class CourseVO {
    private final Long id;
    private final String courseName;
    private final String category;
    private final CourseDifficulty difficulty;
    private final Integer durationMinutes;
    private final Integer defaultCapacity;
    private final String description;
    private final CourseStatus status;
    private final String createdAt;
    private final String updatedAt;

    public CourseVO(Long id, String courseName, String category, CourseDifficulty difficulty,
            Integer durationMinutes, Integer defaultCapacity, String description, CourseStatus status,
            String createdAt, String updatedAt) {
        this.id = id;
        this.courseName = courseName;
        this.category = category;
        this.difficulty = difficulty;
        this.durationMinutes = durationMinutes;
        this.defaultCapacity = defaultCapacity;
        this.description = description;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getCourseName() {
        return courseName;
    }

    public String getCategory() {
        return category;
    }

    public CourseDifficulty getDifficulty() {
        return difficulty;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public Integer getDefaultCapacity() {
        return defaultCapacity;
    }

    public String getDescription() {
        return description;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
