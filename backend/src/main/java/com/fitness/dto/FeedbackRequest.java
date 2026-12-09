package com.fitness.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 会员意见反馈。 */
public class FeedbackRequest {
    @NotBlank(message = "反馈分类不能为空")
    @Size(max = 50, message = "反馈分类长度不能超过 50 个字符")
    private String category;

    @NotBlank(message = "反馈标题不能为空")
    @Size(max = 120, message = "反馈标题长度不能超过 120 个字符")
    private String title;

    @NotBlank(message = "反馈内容不能为空")
    @Size(max = 3000, message = "反馈内容长度不能超过 3000 个字符")
    private String content;

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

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
}
