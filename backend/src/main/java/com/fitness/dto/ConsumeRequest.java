package com.fitness.dto;

import com.fitness.common.enums.PaymentMethod;
import com.fitness.common.enums.TransactionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 登记储值扣款或现金、扫码消费。 */
public class ConsumeRequest {
    @NotNull(message = "会员编号不能为空")
    @Positive(message = "会员编号必须大于 0")
    private Long memberId;

    @Positive(message = "储值卡编号必须大于 0")
    private Long cardId;

    @NotNull(message = "支付方式不能为空")
    private PaymentMethod paymentMethod;

    private TransactionType txType;

    @NotNull(message = "消费金额不能为空")
    @DecimalMin(value = "0.01", message = "消费金额至少为 0.01 元")
    @Digits(integer = 8, fraction = 2, message = "金额最多 8 位整数和 2 位小数")
    private BigDecimal amount;

    @NotBlank(message = "消费项目不能为空")
    @Size(max = 500, message = "消费项目长度不能超过 500 个字符")
    private String itemDesc;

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

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public TransactionType getTxType() {
        return txType;
    }

    public void setTxType(TransactionType txType) {
        this.txType = txType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getItemDesc() {
        return itemDesc;
    }

    public void setItemDesc(String itemDesc) {
        this.itemDesc = itemDesc;
    }
}
