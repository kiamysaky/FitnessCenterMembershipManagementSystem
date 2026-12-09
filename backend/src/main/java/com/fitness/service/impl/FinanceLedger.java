package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.enums.PaymentMethod;
import com.fitness.common.enums.TransactionStatus;
import com.fitness.common.enums.TransactionType;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.entity.FinanceTransaction;
import com.fitness.mapper.FinanceTransactionMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** 复用流水生成与账目检索规则。 */
@Component
class FinanceLedger {
    private final FinanceTransactionMapper transactions;

    FinanceLedger(FinanceTransactionMapper transactions) {
        this.transactions = transactions;
    }

    FinanceTransaction record(Long memberId, Long cardId, TransactionType type, BigDecimal amount,
                              PaymentMethod method, Long originalId, String description, LoginUser operator, String now) {
        FinanceTransaction transaction = new FinanceTransaction();
        transaction.setTxNo("TX" + UUID.randomUUID().toString().replace("-", ""));
        transaction.setMemberId(memberId);
        transaction.setCardId(cardId);
        transaction.setTxType(type);
        transaction.setAmount(amount.setScale(2));
        transaction.setPaymentMethod(method);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setRefTxId(originalId);
        transaction.setItemDesc(description);
        transaction.setOperatorId(operator.getUserId());
        transaction.setCreatedAt(now);
        transactions.insert(transaction);
        return transaction;
    }

    LambdaQueryWrapper<FinanceTransaction> matching(TransactionSearchRequest filter, Long memberId) {
        LocalDate start = filter.getStartDate();
        LocalDate end = filter.getEndDate();
        BookingAgenda.requireDateRange(start, end);
        return Wrappers.<FinanceTransaction>lambdaQuery()
                .eq(memberId != null, FinanceTransaction::getMemberId, memberId)
                .eq(filter.getTxType() != null, FinanceTransaction::getTxType, filter.getTxType())
                .eq(filter.getPaymentMethod() != null, FinanceTransaction::getPaymentMethod, filter.getPaymentMethod())
                .eq(filter.getStatus() != null, FinanceTransaction::getStatus, filter.getStatus())
                .ge(start != null, FinanceTransaction::getCreatedAt, start)
                .lt(end != null, FinanceTransaction::getCreatedAt, end == null ? null : end.plusDays(1))
                .orderByDesc(FinanceTransaction::getCreatedAt, FinanceTransaction::getId);
    }
}
