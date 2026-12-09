package com.fitness.vo;

import com.fitness.common.enums.PaymentMethod;
import com.fitness.common.enums.TransactionStatus;
import com.fitness.common.enums.TransactionType;
import java.math.BigDecimal;

/** 财务流水及退款关联。 */
public final class TransactionVO {
    private final Long id;
    private final String txNo;
    private final Long memberId;
    private final Long cardId;
    private final TransactionType txType;
    private final BigDecimal amount;
    private final PaymentMethod paymentMethod;
    private final TransactionStatus status;
    private final Long refTxId;
    private final String itemDesc;
    private final Long operatorId;
    private final String createdAt;

    public TransactionVO(Long id, String txNo, Long memberId, Long cardId, TransactionType txType,
            BigDecimal amount, PaymentMethod paymentMethod, TransactionStatus status, Long refTxId,
            String itemDesc, Long operatorId, String createdAt) {
        this.id = id;
        this.txNo = txNo;
        this.memberId = memberId;
        this.cardId = cardId;
        this.txType = txType;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.refTxId = refTxId;
        this.itemDesc = itemDesc;
        this.operatorId = operatorId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getTxNo() {
        return txNo;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getCardId() {
        return cardId;
    }

    public TransactionType getTxType() {
        return txType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public Long getRefTxId() {
        return refTxId;
    }

    public String getItemDesc() {
        return itemDesc;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
