package com.fitness.vo;

import com.fitness.common.enums.AnnouncementStatus;

/** 场馆公告。 */
public final class AnnouncementVO {
    private final Long id;
    private final String title;
    private final String content;
    private final Boolean pinned;
    private final AnnouncementStatus status;
    private final Long authorId;
    private final String publishedAt;
    private final String updatedAt;

    public AnnouncementVO(Long id, String title, String content, Boolean pinned, AnnouncementStatus status,
            Long authorId, String publishedAt, String updatedAt) {
        this.id = id;
        this.title = title;
        this.content = content;
        this.pinned = pinned;
        this.status = status;
        this.authorId = authorId;
        this.publishedAt = publishedAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Boolean getPinned() {
        return pinned;
    }

    public AnnouncementStatus getStatus() {
        return status;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
