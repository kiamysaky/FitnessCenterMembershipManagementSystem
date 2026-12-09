package com.fitness.vo;

/** 用户站内提醒。 */
public final class NotificationVO {
    private final Long id;
    private final Long userId;
    private final String title;
    private final String content;
    private final String bizType;
    private final Boolean isRead;
    private final String createdAt;

    public NotificationVO(Long id, Long userId, String title, String content, String bizType, Boolean isRead,
            String createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.bizType = bizType;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public String getBizType() {
        return bizType;
    }

    public Boolean getIsRead() {
        return isRead;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
