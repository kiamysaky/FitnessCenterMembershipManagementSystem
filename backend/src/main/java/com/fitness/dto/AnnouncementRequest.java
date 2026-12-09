package com.fitness.dto;

import com.fitness.common.enums.AnnouncementStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 场馆公告发布及置顶。 */
public class AnnouncementRequest {
    @NotBlank(message = "公告标题不能为空")
    @Size(max = 120, message = "公告标题长度不能超过 120 个字符")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Size(max = 5000, message = "公告内容长度不能超过 5000 个字符")
    private String content;

    private boolean pinned;

    private AnnouncementStatus status;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean getPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public AnnouncementStatus getStatus() {
        return status;
    }

    public void setStatus(AnnouncementStatus status) {
        this.status = status;
    }
}
