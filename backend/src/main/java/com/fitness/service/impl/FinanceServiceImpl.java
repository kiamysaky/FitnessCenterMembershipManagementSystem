package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PaymentMethod;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.TransactionStatus;
import com.fitness.common.enums.TransactionType;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.ConsumeRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.entity.FinanceTransaction;
import com.fitness.entity.MemberCard;
import com.fitness.entity.MemberProfile;
import com.fitness.mapper.FinanceTransactionMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.FinanceService;
import com.fitness.vo.TransactionVO;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 处理收银、储值扣款与全额退款。 */
@Service
public class FinanceServiceImpl implements FinanceService {
    private final FinanceTransactionMapper transactions;
    private final MemberCardMapper cards;
    private final MemberAccess access;
    private final MemberEligibility eligibility;
    private final FinanceLedger ledger;
    private final AuditLogService audit;
    private final BusinessTime time;

    public FinanceServiceImpl(FinanceTransactionMapper transactions, MemberCardMapper cards, MemberAccess access,
                              MemberEligibility eligibility, FinanceLedger ledger, AuditLogService audit,
                              BusinessTime time) {
        this.transactions = transactions;
        this.cards = cards;
        this.access = access;
        this.eligibility = eligibility;
        this.ledger = ledger;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public PageResult<TransactionVO> list(TransactionSearchRequest filter, LoginUser operator) {
        Long owner = access.scopeMember(filter.getMemberId(), operator);
        return PageQueries.fetch(transactions, ledger.matching(filter, owner), filter, this::toView);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransactionVO consume(ConsumeRequest request, LoginUser operator) {
        MemberProfile member = eligibility.requireActive(request.getMemberId());
        boolean stored = request.getPaymentMethod() == PaymentMethod.CARD_BALANCE;
        TransactionType type = stored ? TransactionType.STORED_CONSUME : TransactionType.GOODS_RENTAL;
        if (request.getTxType() != null && request.getTxType() != type) {
            throw new BusinessException("消费类型与支付方式不匹配");
        }
        String now = time.now();
        Long cardId = stored ? debitBalance(request, member.getId(), now) : null;
        FinanceTransaction sale = ledger.record(member.getId(), cardId, type, request.getAmount(),
                request.getPaymentMethod(), null, request.getItemDesc().trim(), operator, now);
        eligibility.addPoints(member, request.getAmount(), now);
        audit.record(operator, "FINANCE", type.name(), "消费流水 " + sale.getTxNo());
        return toView(sale);
    }

    /** 原单状态、储值余额、退款流水和审计在同一 SQLite 写事务内提交。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TransactionVO refund(long id, String reason, LoginUser operator) {
        if (operator.getRole() != Role.ADMIN) {
            throw BusinessException.forbidden("仅管理员可审批退款");
        }
        FinanceTransaction original = transactions.selectById(id);
        if (original == null) {
            throw BusinessException.notFound("原交易流水不存在");
        }
        if (original.getStatus() == TransactionStatus.REFUNDED || transactions.exists(
                Wrappers.<FinanceTransaction>lambdaQuery().eq(FinanceTransaction::getRefTxId, id)
                        .eq(FinanceTransaction::getTxType, TransactionType.REFUND))) {
            throw new BusinessException("该订单已退款");
        }
        if (original.getTxType() == TransactionType.REFUND || original.getStatus() != TransactionStatus.SUCCESS) {
            throw new BusinessException("当前交易不支持退款");
        }
        String now = time.now();
        if (original.getPaymentMethod() == PaymentMethod.CARD_BALANCE) {
            MemberCard card = original.getCardId() == null ? null : cards.selectById(original.getCardId());
            if (card == null || card.getCardType() != CardType.STORED_VALUE) {
                throw new BusinessException("原流水缺少可回冲的储值卡");
            }
            updateBalance(card, card.getBalance().add(original.getAmount()), now);
        }
        original.setStatus(TransactionStatus.REFUNDED);
        transactions.updateById(original);
        String description = reason == null || reason.isBlank() ? "交易退款" : reason.trim();
        FinanceTransaction refund = ledger.record(original.getMemberId(), original.getCardId(), TransactionType.REFUND,
                original.getAmount(), original.getPaymentMethod(), original.getId(), description, operator, now);
        audit.record(operator, "FINANCE", "REFUND", "原流水 " + original.getTxNo() + "，退款流水 " + refund.getTxNo());
        return toView(refund);
    }

    private long debitBalance(ConsumeRequest request, long memberId, String now) {
        var available = cards.selectList(eligibility.usableCards(memberId, request.getCardId(), time.today())
                .eq(MemberCard::getCardType, CardType.STORED_VALUE).orderByAsc(MemberCard::getId));
        if (available.isEmpty()) {
            throw new BusinessException("暂无有效可用储值卡");
        }
        MemberCard card = available.stream().filter(value -> value.getBalance().compareTo(request.getAmount()) >= 0)
                .findFirst().orElseThrow(() -> new BusinessException("储值卡余额不足"));
        updateBalance(card, card.getBalance().subtract(request.getAmount()), now);
        return card.getId();
    }

    private void updateBalance(MemberCard card, BigDecimal balance, String now) {
        card.setBalance(balance.setScale(2));
        card.setUpdatedAt(now);
        cards.updateById(card);
    }

    private TransactionVO toView(FinanceTransaction row) {
        return new TransactionVO(row.getId(), row.getTxNo(), row.getMemberId(), row.getCardId(), row.getTxType(),
                row.getAmount().setScale(2), row.getPaymentMethod(), row.getStatus(), row.getRefTxId(), row.getItemDesc(),
                row.getOperatorId(), row.getCreatedAt());
    }
}
