package com.fitness.dto;

import com.fitness.common.enums.CourseDifficulty;
import com.fitness.common.enums.CourseStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 新建或编辑团课课程。 */
public class CourseRequest {
    @NotBlank(message = "课程名称不能为空")
    @Size(max = 80, message = "课程名称长度不能超过 80 个字符")
    private String courseName;

    @NotBlank(message = "课程分类不能为空")
    @Size(max = 50, message = "课程分类长度不能超过 50 个字符")
    private String category;

    @NotNull(message = "课程难度不能为空")
    private CourseDifficulty difficulty;

    @NotNull(message = "课程时长不能为空")
    @Positive(message = "课程时长必须大于 0")
    private Integer durationMinutes;

    @NotNull(message = "默认容量不能为空")
    @Positive(message = "默认容量必须大于 0")
    private Integer defaultCapacity;

    @Size(max = 500, message = "课程简介长度不能超过 500 个字符")
    private String description;

    private CourseStatus status;

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public CourseDifficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(CourseDifficulty difficulty) {
        this.difficulty = difficulty;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Integer getDefaultCapacity() {
        return defaultCapacity;
    }

    public void setDefaultCapacity(Integer defaultCapacity) {
        this.defaultCapacity = defaultCapacity;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CourseStatus getStatus() {
        return status;
    }

    public void setStatus(CourseStatus status) {
        this.status = status;
    }
}
