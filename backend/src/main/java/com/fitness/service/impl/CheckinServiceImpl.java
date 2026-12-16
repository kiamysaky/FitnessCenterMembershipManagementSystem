package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.CheckinStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CheckinRequest;
import com.fitness.dto.PageRequest;
import com.fitness.entity.CheckinRecord;
import com.fitness.entity.MemberCard;
import com.fitness.mapper.CheckinRecordMapper;
import com.fitness.mapper.GymEquipmentMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.service.CheckinService;
import com.fitness.vo.CheckinPageVO;
import com.fitness.vo.CheckinVO;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 前台代办与会员自助签到、签退，原子维护次卡余次和签到记录。 */
@Service
public class CheckinServiceImpl implements CheckinService {
    private final CheckinRecordMapper checkins;
    private final GymEquipmentMapper equipment;
    private final MemberCardMapper cards;
    private final MemberProfileMapper members;
    private final MemberAccess access;
    private final MemberEligibility eligibility;
    private final BusinessTime time;

    public CheckinServiceImpl(CheckinRecordMapper checkins, MemberCardMapper cards, MemberProfileMapper members,
                              GymEquipmentMapper equipment, MemberAccess access, MemberEligibility eligibility,
                              BusinessTime time) {
        this.checkins = checkins;
        this.equipment = equipment;
        this.cards = cards;
        this.members = members;
        this.access = access;
        this.eligibility = eligibility;
        this.time = time;
    }

    @Override
    public CheckinPageVO list(Long memberId, CheckinStatus status, LocalDate startDate, LocalDate endDate,
                              PageRequest page, LoginUser operator) {
        BookingAgenda.requireDateRange(startDate, endDate);
        Long owner = access.scopeMember(memberId, operator);
        long inGym = inGymCount(operator.getRole() == Role.MEMBER ? owner : null);
        PageResult<CheckinVO> result = PageQueries.fetch(checkins, Wrappers.<CheckinRecord>lambdaQuery()
                .eq(owner != null, CheckinRecord::getMemberId, owner)
                .eq(status != null, CheckinRecord::getStatus, status)
                .ge(startDate != null, CheckinRecord::getCheckInTime, startDate)
                .lt(endDate != null, CheckinRecord::getCheckInTime, endDate == null ? null : endDate.plusDays(1))
                .orderByDesc(CheckinRecord::getCheckInTime, CheckinRecord::getId), page,
                record -> toView(record, null, null));
        return new CheckinPageVO(result.getRecords(), result.getTotal(), result.getPageNum(), result.getPageSize(), inGym);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckinVO checkIn(CheckinRequest request, LoginUser operator) {
        if (request == null) {
            request = new CheckinRequest();
        }
        long memberId = resolveMemberId(request, operator);
        eligibility.requireActive(memberId);
        if (inGymCount(memberId) > 0) {
            throw new BusinessException("该会员当前已在场馆内，请勿重复签到");
        }

        LocalDate today = time.today();
        MemberCard card = cards.selectOne(eligibility.usableCards(memberId, request.getCardId(), today)
                .orderByAsc(MemberCard::getId).last("LIMIT 1"));
        if (card == null) {
            throw new BusinessException("暂无有效可用会员卡（已冻结/已过期/余次不足）");
        }
        String now = time.now();
        if (card.getCardType() == CardType.TIMES) {
            eligibility.deductUse(card, now);
        }
        CheckinRecord record = new CheckinRecord();
        record.setMemberId(memberId);
        record.setCardId(card.getId());
        record.setCheckInTime(now);
        record.setStatus(CheckinStatus.IN_GYM);
        record.setOperatorId(operator.getUserId());
        String remark = request.getRemark();
        record.setRemark(operator.getRole() == Role.MEMBER && (remark == null || remark.isBlank())
                ? "会员自助签到" : remark);
        checkins.insert(record);
        return toView(record, card, inGymCount(null));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheckinVO checkOut(long id, LoginUser operator) {
        CheckinRecord record = checkins.selectById(id);
        if (record == null) {
            throw BusinessException.notFound("签到记录不存在");
        }
        if (operator.getRole() == Role.MEMBER && !record.getMemberId().equals(operator.getMemberId())) {
            throw BusinessException.forbidden("无权签退其他会员的入场记录");
        }
        if (record.getCheckOutTime() != null || record.getStatus() != CheckinStatus.IN_GYM) {
            throw new BusinessException("该入场记录已签退");
        }
        String now = time.now();
        long minutes = ChronoUnit.MINUTES.between(OffsetDateTime.parse(record.getCheckInTime()), OffsetDateTime.parse(now));
        record.setCheckOutTime(now);
        record.setDurationMinutes(Math.max(0, minutes));
        record.setStatus(CheckinStatus.CHECKED_OUT);
        checkins.updateById(record);
        long remaining = checkins.selectCount(Wrappers.<CheckinRecord>lambdaQuery()
                .eq(CheckinRecord::getStatus, CheckinStatus.IN_GYM));
        equipment.releaseExcessInMainStore(remaining, now);
        return toView(record, null, remaining);
    }

    /** 自助签到只取登录账号绑定的档案，同时提交的会员 ID 和关键词均须指向本人。 */
    private long resolveMemberId(CheckinRequest request, LoginUser operator) {
        String keyword = request.getKeyword();
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        if (operator.getRole() == Role.MEMBER) {
            Long owner = access.scopeMember(null, operator);
            if ((request.getMemberId() != null && !owner.equals(request.getMemberId()))
                    || (hasKeyword && !owner.equals(members.findByCheckinKeyword(keyword.trim())))) {
                throw BusinessException.forbidden("会员仅可为本人办理入场签到");
            }
            return owner;
        }
        if (request.getMemberId() != null) {
            return request.getMemberId();
        }
        if (!hasKeyword) {
            throw new BusinessException("请输入会员编号或手机号");
        }
        Long memberId = members.findByCheckinKeyword(keyword.trim());
        if (memberId == null) {
            throw BusinessException.notFound("会员档案不存在");
        }
        return memberId;
    }

    private long inGymCount(Long memberId) {
        return checkins.selectCount(Wrappers.<CheckinRecord>lambdaQuery()
                .eq(memberId != null, CheckinRecord::getMemberId, memberId).isNull(CheckinRecord::getCheckOutTime));
    }

    private CheckinVO toView(CheckinRecord record, MemberCard card, Long activeInGymCount) {
        Long remainingDays = card == null || card.getEndDate() == null ? null
                : ChronoUnit.DAYS.between(time.today(), LocalDate.parse(card.getEndDate()));
        Integer remainingTimes = card != null && card.getCardType() == CardType.TIMES ? card.getRemainingTimes() : null;
        return new CheckinVO(record.getId(), record.getMemberId(), record.getCardId(), record.getCheckInTime(),
                record.getCheckOutTime(), record.getDurationMinutes(), record.getStatus(), record.getOperatorId(),
                record.getRemark(), activeInGymCount, remainingTimes, remainingDays);
    }
}
