package com.fitness.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 按会员编号、手机号或档案主键办理入场。 */
public class CheckinRequest {
    @Positive(message = "会员编号必须大于 0")
    private Long memberId;

    @Positive(message = "会员卡编号必须大于 0")
    private Long cardId;

    @Size(max = 50, message = "会员编号或手机号长度不能超过 50 个字符")
    private String keyword;

    @Size(max = 500, message = "备注长度不能超过 500 个字符")
    private String remark;

    public Long getMemberId() {
        return memberId;
    }

    public void setMemberId(Long memberId) {
        this.memberId = memberId;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
