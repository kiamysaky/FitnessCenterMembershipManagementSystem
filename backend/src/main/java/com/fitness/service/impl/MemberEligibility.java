package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.MemberLevel;
import com.fitness.common.enums.CardStatus;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.MemberStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.entity.MemberCard;
import com.fitness.entity.MemberProfile;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.mapper.MemberProfileMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.stereotype.Component;

/** 复用会员状态、持卡有效期和积分规则。 */
@Component
class MemberEligibility {
    private final MemberProfileMapper members;
    private final MemberCardMapper cards;

    MemberEligibility(MemberProfileMapper members, MemberCardMapper cards) {
        this.members = members;
        this.cards = cards;
    }

    MemberProfile requireActive(long memberId) {
        MemberProfile member = members.selectById(memberId);
        if (member == null) {
            throw BusinessException.notFound("会员档案不存在");
        }
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessException("会员状态必须为正常");
        }
        return member;
    }

    LambdaQueryWrapper<MemberCard> usableCards(long memberId, Long cardId, LocalDate date) {
        String day = date.toString();
        return Wrappers.<MemberCard>lambdaQuery()
                .eq(MemberCard::getMemberId, memberId).eq(cardId != null, MemberCard::getId, cardId)
                .eq(MemberCard::getStatus, CardStatus.ACTIVE).le(MemberCard::getStartDate, day)
                .and(query -> query.isNull(MemberCard::getEndDate).or().ge(MemberCard::getEndDate, day))
                .and(query -> query.notIn(MemberCard::getCardType, CardType.TIMES, CardType.PRIVATE_PACKAGE)
                        .or().gt(MemberCard::getRemainingTimes, 0));
    }

    /** 调用方在写事务中持有 SQLite 写锁，校验通过后的余次可安全扣减。 */
    void deductUse(MemberCard card, String now) {
        card.setRemainingTimes(card.getRemainingTimes() - 1);
        if (card.getRemainingTimes() == 0) {
            card.setStatus(CardStatus.DEPLETED);
        }
        card.setUpdatedAt(now);
        cards.updateById(card);
    }

    void addPoints(MemberProfile member, BigDecimal amount, String now) {
        long points = member.getPoints() + amount.longValue();
        if (points > Integer.MAX_VALUE) {
            throw new BusinessException("会员积分超出允许范围");
        }
        member.setPoints((int) points);
        member.setLevelName(MemberLevel.forPoints(member.getPoints()));
        member.setUpdatedAt(now);
        members.updateById(member);
    }
}
