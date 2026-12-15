package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.enums.CardAlertType;
import com.fitness.common.enums.CardStatus;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.MemberStatus;
import com.fitness.common.enums.PaymentMethod;
import com.fitness.common.enums.PlanStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.TransactionType;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.OpenCardRequest;
import com.fitness.dto.RenewCardRequest;
import com.fitness.entity.CardPlan;
import com.fitness.entity.FinanceTransaction;
import com.fitness.entity.MemberCard;
import com.fitness.entity.MemberProfile;
import com.fitness.mapper.CardPlanMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.MemberCardService;
import com.fitness.vo.CardAlertVO;
import com.fitness.vo.MemberCardVO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 执行办卡、续费、冻结解冻、挂失补卡与预警查询。 */
@Service
public class MemberCardServiceImpl implements MemberCardService {
    private static final int EXPIRY_ALERT_DAYS = 7;
    private static final int LOW_TIMES = 3;
    private static final BigDecimal LOW_BALANCE = new BigDecimal("100.00");
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999.99");
    private static final LocalDate MAX_END_DATE = LocalDate.of(9999, 12, 31);

    private final MemberCardMapper cards;
    private final CardPlanMapper plans;
    private final MemberProfileMapper members;
    private final FinanceLedger ledger;
    private final MemberEligibility eligibility;
    private final AuditLogService audit;
    private final MemberAccess access;
    private final BusinessTime time;

    public MemberCardServiceImpl(MemberCardMapper cards, CardPlanMapper plans, MemberProfileMapper members,
                                 FinanceLedger ledger, MemberEligibility eligibility, AuditLogService audit,
                                 MemberAccess access, BusinessTime time) {
        this.cards = cards;
        this.plans = plans;
        this.members = members;
        this.ledger = ledger;
        this.eligibility = eligibility;
        this.audit = audit;
        this.access = access;
        this.time = time;
    }

    @Override
    public List<MemberCardVO> list(Long memberId, LoginUser operator) {
        return listCards(scopedCards(memberId, operator));
    }

    @Override
    public List<MemberCardVO> listForStudent(long memberId, long coachId) {
        access.requireStudent(memberId, coachId);
        return listCards(Wrappers.<MemberCard>lambdaQuery().eq(MemberCard::getMemberId, memberId));
    }

    private List<MemberCardVO> listCards(LambdaQueryWrapper<MemberCard> query) {
        LocalDate today = time.today();
        List<MemberCard> visibleCards = cards.selectList(query.orderByDesc(MemberCard::getId));
        if (visibleCards.isEmpty()) {
            return List.of();
        }
        List<Long> planIds = visibleCards.stream().map(MemberCard::getPlanId).distinct().toList();
        Map<Long, String> planNames = plans.selectByIds(planIds).stream()
                .collect(Collectors.toMap(CardPlan::getId, CardPlan::getPlanName));
        return visibleCards.stream().map(card -> toView(card, today, planNames.get(card.getPlanId()))).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberCardVO openCard(OpenCardRequest request, LoginUser operator) {
        MemberProfile member = requireActiveMember(request.getMemberId());
        CardPlan plan = requireOnSalePlan(request.getPlanId());
        validatePayment(request.getPaymentMethod());
        LocalDate today = time.today();
        String now = time.now();

        MemberCard card = new MemberCard();
        card.setCardNo(nextCardNo(today));
        card.setMemberId(member.getId());
        card.setPlanId(plan.getId());
        card.setCardType(plan.getCardType());
        card.setStartDate(today.toString());
        card.setEndDate(expiryAfter(today, plan.getDurationDays()));
        card.setTotalTimes(plan.getTotalTimes());
        card.setRemainingTimes(plan.getTotalTimes());
        card.setBalance(plan.getInitialBalance());
        card.setStatus(CardStatus.ACTIVE);
        card.setCreatedAt(now);
        card.setUpdatedAt(now);
        cards.insert(card);

        recordSale(card, member, plan.getPrice(), request.getPaymentMethod(), TransactionType.OPEN_CARD, operator, now);
        return toView(card, today, plan.getPlanName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberCardVO renewCard(long id, RenewCardRequest request, LoginUser operator) {
        MemberCard card = requireCard(id);
        if (card.getStatus() == CardStatus.LOST || card.getStatus() == CardStatus.FROZEN) {
            throw new BusinessException("挂失或冻结的会员卡无法续费");
        }
        MemberProfile member = requireActiveMember(card.getMemberId());
        CardPlan plan = requireOnSalePlan(request.getPlanId() == null ? card.getPlanId() : request.getPlanId());
        if (plan.getCardType() != card.getCardType()) {
            throw new BusinessException("续费套餐必须与会员卡卡型一致");
        }
        validatePayment(request.getPaymentMethod());
        BigDecimal amount = purchaseRenewal(card, plan, request.getAmount());
        LocalDate today = time.today();
        LocalDate previousExpiry = card.getEndDate() == null ? today : LocalDate.parse(card.getEndDate());
        LocalDate base = previousExpiry.isAfter(today) ? previousExpiry : today;
        String now = time.now();
        card.setEndDate(expiryAfter(base, plan.getDurationDays()));
        card.setPlanId(plan.getId());
        card.setStatus(CardStatus.ACTIVE);
        card.setUpdatedAt(now);
        cards.updateById(card);

        recordSale(card, member, amount, request.getPaymentMethod(), TransactionType.RENEW_CARD, operator, now);
        return toView(card, today, plan.getPlanName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberCardVO freezeCard(long id, String reason, LoginUser operator) {
        MemberCard card = requireCard(id);
        LocalDate today = time.today();
        if (effectiveStatus(card, today) != CardStatus.ACTIVE) {
            throw new BusinessException("仅可冻结有效且未冻结的会员卡");
        }
        card.setStatus(CardStatus.FROZEN);
        card.setFrozenAt(today.toString());
        card.setRemark(reason);
        card.setUpdatedAt(time.now());
        cards.updateById(card);
        audit.record(operator, "MEMBER_CARD", "FREEZE_CARD", "冻结会员卡 " + card.getCardNo());
        return toView(card, today);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberCardVO unfreezeCard(long id, LoginUser operator) {
        MemberCard card = requireCard(id);
        if (card.getStatus() != CardStatus.FROZEN || card.getFrozenAt() == null) {
            throw new BusinessException("仅可解冻已冻结的会员卡");
        }
        LocalDate today = time.today();
        long frozenDays = Math.max(0, ChronoUnit.DAYS.between(LocalDate.parse(card.getFrozenAt()), today));
        if (card.getEndDate() != null) {
            card.setEndDate(extendDate(LocalDate.parse(card.getEndDate()), frozenDays));
        }
        card.setStatus(CardStatus.ACTIVE);
        card.setFrozenAt(null);
        card.setUpdatedAt(time.now());
        cards.updateById(card);
        audit.record(operator, "MEMBER_CARD", "UNFREEZE_CARD", "解冻会员卡 " + card.getCardNo() + "，冻结 " + frozenDays + " 天");
        return toView(card, today);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberCardVO reportLossAndReplace(long id, String reason, LoginUser operator) {
        MemberCard old = requireCard(id);
        LocalDate today = time.today();
        CardStatus status = effectiveStatus(old, today);
        if (status != CardStatus.ACTIVE && status != CardStatus.FROZEN) {
            throw new BusinessException("仅可为正常或冻结的会员卡挂失补卡");
        }

        String now = time.now();
        MemberCard replacement = new MemberCard();
        replacement.setCardNo(nextCardNo(today));
        replacement.setMemberId(old.getMemberId());
        replacement.setPlanId(old.getPlanId());
        replacement.setCardType(old.getCardType());
        replacement.setStartDate(old.getStartDate());
        replacement.setEndDate(old.getEndDate());
        replacement.setTotalTimes(old.getTotalTimes());
        replacement.setRemainingTimes(old.getRemainingTimes());
        replacement.setBalance(old.getBalance());
        replacement.setStatus(status);
        replacement.setFrozenAt(old.getFrozenAt());
        replacement.setRemark("补发自原卡 " + old.getCardNo());
        replacement.setCreatedAt(now);
        replacement.setUpdatedAt(now);

        old.setStatus(CardStatus.LOST);
        old.setRemark(reason);
        old.setUpdatedAt(now);
        cards.updateById(old);
        cards.insert(replacement);
        audit.record(operator, "MEMBER_CARD", "REPORT_LOSS", "原卡 " + old.getCardNo() + "，补发 " + replacement.getCardNo());
        return toView(replacement, today);
    }

    @Override
    public List<CardAlertVO> listAlerts(Long memberId, LoginUser operator) {
        LocalDate today = time.today();
        String dateString = today.toString();
        List<MemberCard> activeCards = cards.selectList(scopedCards(memberId, operator)
                .eq(MemberCard::getStatus, CardStatus.ACTIVE)
                .le(MemberCard::getStartDate, dateString)
                .and(end -> end.isNull(MemberCard::getEndDate).or().ge(MemberCard::getEndDate, dateString))
                .orderByAsc(MemberCard::getId));
        List<CardAlertVO> result = new ArrayList<>();
        for (MemberCard card : activeCards) {
            List<CardAlertType> types = new ArrayList<>();
            Long days = card.getEndDate() == null ? null
                    : ChronoUnit.DAYS.between(today, LocalDate.parse(card.getEndDate()));
            if (days != null && days <= EXPIRY_ALERT_DAYS) {
                types.add(CardAlertType.EXPIRING_SOON);
            }
            if (card.getCardType().usesTimes() && card.getRemainingTimes() <= LOW_TIMES) {
                types.add(CardAlertType.LOW_TIMES);
            }
            if (card.getCardType() == CardType.STORED_VALUE && card.getBalance().compareTo(LOW_BALANCE) <= 0) {
                types.add(CardAlertType.LOW_BALANCE);
            }
            if (!types.isEmpty()) {
                result.add(new CardAlertVO(card.getId(), card.getCardNo(), card.getMemberId(), card.getCardType(),
                        card.getEndDate(), days, card.getRemainingTimes(), card.getBalance().setScale(2), types));
            }
        }
        return result;
    }

    private LambdaQueryWrapper<MemberCard> scopedCards(Long memberId, LoginUser operator) {
        Long owner = access.scopeMember(memberId, operator);
        LambdaQueryWrapper<MemberCard> query = Wrappers.<MemberCard>lambdaQuery()
                .eq(owner != null, MemberCard::getMemberId, owner);
        if (operator.getRole() == Role.COACH && owner == null) {
            String assigned = MemberProfileMapper.COACH_MEMBERS.replace("#{coachId}", "{0}");
            query.apply("member_id IN (" + assigned + ")", access.requireCoachId(operator));
        }
        return query;
    }

    private MemberProfile requireActiveMember(long memberId) {
        MemberProfile member = members.selectById(memberId);
        if (member == null) {
            throw BusinessException.notFound("会员档案不存在");
        }
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException("仅可为正常状态的会员办卡或续费");
        }
        return member;
    }

    private CardPlan requireOnSalePlan(long planId) {
        CardPlan plan = plans.selectById(planId);
        if (plan == null) {
            throw BusinessException.notFound("套餐不存在");
        }
        if (plan.getStatus() != PlanStatus.ON_SALE) {
            throw new BusinessException("套餐已下架");
        }
        return plan;
    }

    private MemberCard requireCard(long id) {
        MemberCard card = cards.selectById(id);
        if (card == null) {
            throw BusinessException.notFound("会员卡不存在");
        }
        return card;
    }

    private void validatePayment(PaymentMethod method) {
        if (method == PaymentMethod.CARD_BALANCE) {
            throw new BusinessException("办卡与续费须使用现金、微信或支付宝支付");
        }
    }

    private BigDecimal purchaseRenewal(MemberCard card, CardPlan plan, BigDecimal amount) {
        if (card.getCardType() == CardType.STORED_VALUE) {
            if (amount == null) {
                throw new BusinessException("请输入储值充值金额");
            }
            BigDecimal balance = card.getBalance().add(amount);
            if (balance.compareTo(MAX_BALANCE) > 0) {
                throw new BusinessException("充值后余额超出允许范围");
            }
            card.setBalance(balance);
            return amount;
        }
        if (amount != null && amount.compareTo(plan.getPrice()) != 0) {
            throw new BusinessException("支付金额必须与续费套餐售价一致");
        }
        if (card.getCardType().usesTimes()) {
            long total = (long) card.getTotalTimes() + plan.getTotalTimes();
            if (total > Integer.MAX_VALUE) {
                throw new BusinessException("累计次数超出允许范围");
            }
            card.setTotalTimes((int) total);
            card.setRemainingTimes(card.getRemainingTimes() + plan.getTotalTimes());
        }
        return plan.getPrice();
    }

    /** 财务流水、积分与审计作为卡务事务的一部分提交。 */
    private void recordSale(MemberCard card, MemberProfile member, BigDecimal amount, PaymentMethod method,
                            TransactionType type, LoginUser operator, String now) {
        String description = type == TransactionType.OPEN_CARD ? "会员办卡" : "会员卡续费";
        FinanceTransaction transaction = ledger.record(member.getId(), card.getId(), type, amount, method,
                null, description, operator, now);
        eligibility.addPoints(member, amount, now);
        audit.record(operator, "MEMBER_CARD", type.name(), "会员卡 " + card.getCardNo() + "，流水 " + transaction.getTxNo());
    }

    /** SQLite 在事务开始时取得写锁，因此序号读取与插入保持原子性。 */
    private String nextCardNo(LocalDate today) {
        return String.format(Locale.ROOT, "MC%s%04d",
                today.format(DateTimeFormatter.BASIC_ISO_DATE), cards.nextCardSequence());
    }

    private String expiryAfter(LocalDate date, int days) {
        return days == 0 ? null : extendDate(date, days);
    }

    private String extendDate(LocalDate date, long days) {
        LocalDate endDate = date.plusDays(days);
        if (endDate.isAfter(MAX_END_DATE)) {
            throw new BusinessException("会员卡到期日超出允许范围");
        }
        return endDate.toString();
    }

    private CardStatus effectiveStatus(MemberCard card, LocalDate today) {
        if (card.getStatus() == CardStatus.ACTIVE && card.getEndDate() != null
                && LocalDate.parse(card.getEndDate()).isBefore(today)) {
            return CardStatus.EXPIRED;
        }
        return card.getStatus();
    }

    private MemberCardVO toView(MemberCard card, LocalDate today) {
        return toView(card, today, plans.selectById(card.getPlanId()).getPlanName());
    }

    private MemberCardVO toView(MemberCard card, LocalDate today, String planName) {
        return new MemberCardVO(card.getId(), card.getCardNo(), card.getMemberId(), card.getPlanId(), card.getCardType(),
                card.getStartDate(), card.getEndDate(), card.getTotalTimes(), card.getRemainingTimes(),
                card.getBalance().setScale(2), effectiveStatus(card, today), card.getFrozenAt(), card.getRemark(),
                card.getCreatedAt(), card.getUpdatedAt(), planName);
    }
}
