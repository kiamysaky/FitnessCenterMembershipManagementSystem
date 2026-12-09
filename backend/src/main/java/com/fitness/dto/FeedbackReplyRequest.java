package com.fitness.dto;

import com.fitness.common.enums.FeedbackStatus;
import jakarta.validation.constraints.Size;

/** 处理反馈或关闭已回复反馈。 */
public class FeedbackReplyRequest {
    @Size(max = 3000, message = "回复内容长度不能超过 3000 个字符")
    private String replyContent;

    private FeedbackStatus status;

    public String getReplyContent() {
        return replyContent;
    }

    public void setReplyContent(String replyContent) {
        this.replyContent = replyContent;
    }

    public FeedbackStatus getStatus() {
        return status;
    }

    public void setStatus(FeedbackStatus status) {
        this.status = status;
    }
}
