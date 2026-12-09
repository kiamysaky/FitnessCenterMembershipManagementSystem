package com.fitness.vo;

import com.fitness.common.enums.FeedbackStatus;

/** 会员反馈及其处理记录。 */
public final class FeedbackVO {
    private final Long id;
    private final Long memberId;
    private final String category;
    private final String title;
    private final String content;
    private final FeedbackStatus status;
    private final String replyContent;
    private final Long repliedBy;
    private final String repliedAt;
    private final String createdAt;

    public FeedbackVO(Long id, Long memberId, String category, String title, String content,
            FeedbackStatus status, String replyContent, Long repliedBy, String repliedAt, String createdAt) {
        this.id = id;
        this.memberId = memberId;
        this.category = category;
        this.title = title;
        this.content = content;
        this.status = status;
        this.replyContent = replyContent;
        this.repliedBy = repliedBy;
        this.repliedAt = repliedAt;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public String getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public FeedbackStatus getStatus() {
        return status;
    }

    public String getReplyContent() {
        return replyContent;
    }

    public Long getRepliedBy() {
        return repliedBy;
    }

    public String getRepliedAt() {
        return repliedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
