package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PlanStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CardPlanRequest;
import com.fitness.entity.CardPlan;
import com.fitness.entity.MemberCard;
import com.fitness.mapper.CardPlanMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.CardPlanService;
import com.fitness.vo.CardPlanVO;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理全部卡型的销售配置与套餐存续。 */
@Service
public class CardPlanServiceImpl implements CardPlanService {
    private final CardPlanMapper plans;
    private final MemberCardMapper cards;
    private final AuditLogService audit;
    private final BusinessTime time;

    public CardPlanServiceImpl(CardPlanMapper plans, MemberCardMapper cards, AuditLogService audit, BusinessTime time) {
        this.plans = plans;
        this.cards = cards;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public List<CardPlanVO> list(CardType cardType, PlanStatus status, LoginUser operator) {
        if (!canSeeOffSale(operator) && status == PlanStatus.OFF_SALE) {
            return List.of();
        }
        PlanStatus visibleStatus = canSeeOffSale(operator) ? status : PlanStatus.ON_SALE;
        return plans.selectList(Wrappers.<CardPlan>lambdaQuery()
                        .eq(cardType != null, CardPlan::getCardType, cardType)
                        .eq(visibleStatus != null, CardPlan::getStatus, visibleStatus)
                        .orderByAsc(CardPlan::getId)).stream()
                .map(this::toView).toList();
    }

    @Override
    public CardPlanVO get(long planId, LoginUser operator) {
        CardPlan plan = requirePlan(planId);
        if (plan.getStatus() == PlanStatus.OFF_SALE && !canSeeOffSale(operator)) {
            throw BusinessException.notFound("套餐不存在或已下架");
        }
        return toView(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CardPlanVO create(CardPlanRequest request, LoginUser operator) {
        CardPlan plan = new CardPlan();
        plan.setStatus(PlanStatus.ON_SALE);
        plan.setCreatedAt(time.now());
        applyRequest(plan, request);
        plans.insert(plan);
        audit.record(operator, "CARD_PLAN", "CREATE_PLAN", "新建套餐 " + plan.getPlanCode());
        return toView(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CardPlanVO update(long planId, CardPlanRequest request, LoginUser operator) {
        CardPlan plan = requirePlan(planId);
        if (request.getCardType() != plan.getCardType() && hasIssuedCards(planId)) {
            throw new BusinessException("已有会员卡的套餐不能更改卡型");
        }
        applyRequest(plan, request);
        plans.updateById(plan);
        audit.record(operator, "CARD_PLAN", "UPDATE_PLAN", "编辑套餐 " + plan.getPlanCode());
        return toView(plan);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(long planId, LoginUser operator) {
        CardPlan plan = requirePlan(planId);
        if (hasIssuedCards(planId)) {
            if (plan.getStatus() == PlanStatus.OFF_SALE) {
                return;
            }
            plan.setStatus(PlanStatus.OFF_SALE);
            plan.setUpdatedAt(time.now());
            plans.updateById(plan);
            audit.record(operator, "CARD_PLAN", "OFF_SALE", "下架套餐 " + plan.getPlanCode());
        } else {
            plans.deleteById(planId);
            audit.record(operator, "CARD_PLAN", "DELETE_PLAN", "删除套餐 " + plan.getPlanCode());
        }
    }

    private boolean hasIssuedCards(long planId) {
        return cards.exists(Wrappers.<MemberCard>lambdaQuery().eq(MemberCard::getPlanId, planId));
    }

    private CardPlan requirePlan(long planId) {
        CardPlan plan = plans.selectById(planId);
        if (plan == null) {
            throw BusinessException.notFound("套餐不存在");
        }
        return plan;
    }

    private void applyRequest(CardPlan plan, CardPlanRequest request) {
        String code = request.getPlanCode().trim();
        if (plans.exists(Wrappers.<CardPlan>lambdaQuery().eq(CardPlan::getPlanCode, code)
                .ne(plan.getId() != null, CardPlan::getId, plan.getId()))) {
            throw new BusinessException("套餐编码已存在");
        }
        CardType type = request.getCardType();
        if (type.requiresDuration() && request.getDurationDays() == 0) {
            throw new BusinessException("该卡型必须设置有效天数");
        }
        if (type.usesTimes() != (request.getTotalTimes() > 0)) {
            throw new BusinessException(type.usesTimes() ? "该卡型必须设置可用次数" : "该卡型不能设置可用次数");
        }
        if ((type == CardType.STORED_VALUE) != (request.getInitialBalance().signum() > 0)) {
            throw new BusinessException(type == CardType.STORED_VALUE
                    ? "储值卡必须设置初始余额" : "仅储值卡可设置初始余额");
        }
        plan.setPlanCode(code);
        plan.setPlanName(request.getPlanName().trim());
        plan.setCardType(type);
        plan.setPrice(request.getPrice().setScale(2));
        plan.setDurationDays(request.getDurationDays());
        plan.setTotalTimes(request.getTotalTimes());
        plan.setInitialBalance(request.getInitialBalance().setScale(2));
        plan.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            plan.setStatus(request.getStatus());
        }
        plan.setUpdatedAt(time.now());
    }

    private boolean canSeeOffSale(LoginUser user) {
        return user.getRole() == Role.ADMIN || user.getRole() == Role.STAFF;
    }

    private CardPlanVO toView(CardPlan plan) {
        return new CardPlanVO(plan.getId(), plan.getPlanCode(), plan.getPlanName(), plan.getCardType(),
                plan.getPrice().setScale(2), plan.getDurationDays(), plan.getTotalTimes(), plan.getInitialBalance().setScale(2),
                plan.getDescription(), plan.getStatus(), plan.getCreatedAt(), plan.getUpdatedAt());
    }
}
