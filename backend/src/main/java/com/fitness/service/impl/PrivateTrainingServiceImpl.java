package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.TrainingStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.PageRequest;
import com.fitness.dto.PrivateTrainingRequest;
import com.fitness.dto.TrainingRateRequest;
import com.fitness.entity.CoachProfile;
import com.fitness.entity.MemberCard;
import com.fitness.entity.PrivateTrainingBooking;
import com.fitness.mapper.CoachProfileMapper;
import com.fitness.mapper.CourseScheduleMapper;
import com.fitness.mapper.MemberCardMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.mapper.PrivateTrainingBookingMapper;
import com.fitness.service.PrivateTrainingService;
import com.fitness.vo.PrivateTrainingVO;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理私教时段、课包核销与一次性评价。 */
@Service
public class PrivateTrainingServiceImpl implements PrivateTrainingService {
    private static final String NO_PACKAGE = "暂无可用私教课包或剩余课时不足";

    private final PrivateTrainingBookingMapper bookings;
    private final CourseScheduleMapper schedules;
    private final CoachProfileMapper coaches;
    private final MemberProfileMapper members;
    private final MemberCardMapper cards;
    private final MemberAccess access;
    private final MemberEligibility eligibility;
    private final BookingAgenda agenda;
    private final NotificationWriter notifications;
    private final BusinessTime time;

    public PrivateTrainingServiceImpl(PrivateTrainingBookingMapper bookings, CourseScheduleMapper schedules,
                                      CoachProfileMapper coaches, MemberProfileMapper members, MemberCardMapper cards,
                                      MemberAccess access, MemberEligibility eligibility, BookingAgenda agenda,
                                      NotificationWriter notifications, BusinessTime time) {
        this.bookings = bookings;
        this.schedules = schedules;
        this.coaches = coaches;
        this.members = members;
        this.cards = cards;
        this.access = access;
        this.eligibility = eligibility;
        this.agenda = agenda;
        this.notifications = notifications;
        this.time = time;
    }

    @Override
    public PageResult<PrivateTrainingVO> list(Long memberId, Long coachId, LocalDate startDate, LocalDate endDate,
                                               TrainingStatus status, PageRequest page, LoginUser operator) {
        Long owner = operator.getRole() == Role.COACH ? memberId : access.scopeMember(memberId, operator);
        Long instructor = coachId;
        if (operator.getRole() == Role.COACH) {
            instructor = access.requireCoachId(operator);
            if (coachId != null && !coachId.equals(instructor)) {
                throw BusinessException.forbidden("无权查看其他教练的私教预约");
            }
        }
        return PageQueries.fetch(bookings, filter(owner, instructor, startDate, endDate, status)
                .orderByDesc(PrivateTrainingBooking::getTrainingDate, PrivateTrainingBooking::getStartTime,
                        PrivateTrainingBooking::getId), page, this::toView);
    }

    @Override
    public List<PrivateTrainingVO> coachWeek(long coachId, LocalDate start, LocalDate end) {
        return bookings.selectList(filter(null, coachId, start, end, null)
                        .ne(PrivateTrainingBooking::getStatus, TrainingStatus.CANCELLED)
                        .orderByAsc(PrivateTrainingBooking::getTrainingDate, PrivateTrainingBooking::getStartTime))
                .stream().map(this::toView).toList();
    }

    /** 仅接受尚未开课的时段，并为待确认和已确认预约预留可用课时。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateTrainingVO create(PrivateTrainingRequest request, LoginUser operator) {
        Long memberId = access.scopeMember(request.getMemberId(), operator);
        if (memberId == null) {
            throw new BusinessException("会员编号不能为空");
        }
        eligibility.requireActive(memberId);
        agenda.requireActiveCoach(request.getCoachId());
        agenda.requireTimeRange(request.getStartTime(), request.getEndTime());
        String day = request.getTrainingDate().toString();
        String start = request.getStartTime().toString();
        String end = request.getEndTime().toString();
        if (agenda.hasStarted(day, start)) {
            throw new BusinessException("请选择尚未开始的私教时段");
        }

        MemberCard card = findAvailablePackage(memberId, request.getCardId(), request.getTrainingDate());
        long coachId = request.getCoachId();
        if (schedules.coachOverlaps(null, coachId, day, start, end) || bookings.coachOverlaps(coachId, day, start, end)) {
            throw new BusinessException("教练在该时段已有团课或私教预约冲突");
        }
        if (bookings.memberOverlaps(memberId, day, start, end)) {
            throw new BusinessException("会员在该时段已有私教预约");
        }
        String now = time.now();
        PrivateTrainingBooking booking = new PrivateTrainingBooking();
        booking.setMemberId(memberId);
        booking.setCoachId(coachId);
        booking.setCardId(card.getId());
        booking.setTrainingDate(day);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setStatus(TrainingStatus.PENDING);
        booking.setTrainingGoal(request.getTrainingGoal());
        booking.setCreatedAt(now);
        booking.setUpdatedAt(now);
        bookings.insert(booking);
        return toView(booking);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateTrainingVO confirm(long id, LoginUser operator) {
        PrivateTrainingBooking booking = requireBooking(id);
        requireCoachOwner(booking, operator);
        requireStatus(booking, TrainingStatus.PENDING, "只有待确认的私教预约可以确认");
        if (agenda.hasStarted(booking.getTrainingDate(), booking.getStartTime())) {
            throw new BusinessException("该私教预约时段已开始，无法确认");
        }
        booking.setStatus(TrainingStatus.CONFIRMED);
        save(booking);
        notifyMember(booking, "私教预约已确认");
        return toView(booking);
    }

    /** 核销和备注写入同一事务，重试不会重复扣减课包。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateTrainingVO complete(long id, String remark, LoginUser operator) {
        PrivateTrainingBooking booking = requireBooking(id);
        requireCoachOwner(booking, operator);
        requireStatus(booking, TrainingStatus.CONFIRMED, "只有已确认的私教预约可以完成核销");
        MemberCard card = cards.selectOne(eligibility.usableCards(booking.getMemberId(), booking.getCardId(),
                LocalDate.parse(booking.getTrainingDate())).eq(MemberCard::getCardType, CardType.PRIVATE_PACKAGE));
        if (card == null) {
            throw new BusinessException(NO_PACKAGE);
        }
        eligibility.deductUse(card, time.now());
        booking.setStatus(TrainingStatus.COMPLETED);
        booking.setCoachRemark(remark == null || remark.isBlank() ? "教练已完成授课消课" : remark);
        save(booking);
        return toView(booking);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateTrainingVO cancel(long id, LoginUser operator) {
        PrivateTrainingBooking booking = requireBooking(id);
        if (operator.getRole() == Role.MEMBER) {
            access.requireVisible(booking.getMemberId(), operator);
        } else {
            requireCoachOwner(booking, operator);
        }
        if ((booking.getStatus() != TrainingStatus.PENDING && booking.getStatus() != TrainingStatus.CONFIRMED)
                || agenda.hasStarted(booking.getTrainingDate(), booking.getStartTime())) {
            throw new BusinessException("仅可在开课前取消待确认或已确认的私教预约");
        }
        booking.setStatus(TrainingStatus.CANCELLED);
        save(booking);
        if (operator.getRole() == Role.MEMBER) {
            notifications.send(coaches.selectById(booking.getCoachId()).getUserId(), "PRIVATE_TRAINING",
                    "私教预约已取消", slotDescription(booking));
        } else {
            notifyMember(booking, "私教预约已取消");
        }
        return toView(booking);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PrivateTrainingVO rate(long id, TrainingRateRequest request, LoginUser operator) {
        PrivateTrainingBooking booking = requireBooking(id);
        access.requireVisible(booking.getMemberId(), operator);
        requireStatus(booking, TrainingStatus.COMPLETED, "只有已完成的私教预约可以评价");
        if (booking.getRating() != null) {
            throw new BusinessException("该私教预约已评价");
        }
        booking.setRating(request.getRating());
        booking.setReviewComment(request.getReviewComment());
        save(booking);
        coaches.update(null, Wrappers.<CoachProfile>lambdaUpdate().eq(CoachProfile::getId, booking.getCoachId())
                .set(CoachProfile::getAvgRating, bookings.averageRating(booking.getCoachId()))
                .set(CoachProfile::getUpdatedAt, time.now()));
        return toView(booking);
    }

    private MemberCard findAvailablePackage(long memberId, Long cardId, LocalDate trainingDate) {
        OffsetDateTime now = OffsetDateTime.parse(time.now());
        return cards.selectList(eligibility.usableCards(memberId, cardId, now.toLocalDate())
                        .eq(MemberCard::getCardType, CardType.PRIVATE_PACKAGE)
                        .and(w -> w.isNull(MemberCard::getEndDate).or().ge(MemberCard::getEndDate, trainingDate))
                        .orderByAsc(MemberCard::getId)).stream()
                .filter(card -> card.getRemainingTimes() > bookings.reservedLessons(card.getId(),
                        now.toLocalDate().toString(), now.toLocalTime().toString()))
                .findFirst().orElseThrow(() -> new BusinessException(NO_PACKAGE));
    }

    private LambdaQueryWrapper<PrivateTrainingBooking> filter(Long memberId, Long coachId, LocalDate start, LocalDate end,
                                                                TrainingStatus status) {
        BookingAgenda.requireDateRange(start, end);
        return Wrappers.<PrivateTrainingBooking>lambdaQuery()
                .eq(memberId != null, PrivateTrainingBooking::getMemberId, memberId)
                .eq(coachId != null, PrivateTrainingBooking::getCoachId, coachId)
                .ge(start != null, PrivateTrainingBooking::getTrainingDate, start)
                .le(end != null, PrivateTrainingBooking::getTrainingDate, end)
                .eq(status != null, PrivateTrainingBooking::getStatus, status);
    }

    private void requireCoachOwner(PrivateTrainingBooking booking, LoginUser operator) {
        if (operator.getRole() == Role.COACH && booking.getCoachId() != access.requireCoachId(operator)) {
            throw BusinessException.forbidden("无权操作其他教练的私教预约");
        }
    }

    private PrivateTrainingBooking requireBooking(long id) {
        PrivateTrainingBooking booking = bookings.selectById(id);
        if (booking == null) {
            throw BusinessException.notFound("私教预约不存在");
        }
        return booking;
    }

    private void requireStatus(PrivateTrainingBooking booking, TrainingStatus expected, String message) {
        if (booking.getStatus() != expected) {
            throw new BusinessException(message);
        }
    }

    private void save(PrivateTrainingBooking booking) {
        booking.setUpdatedAt(time.now());
        bookings.updateById(booking);
    }

    private void notifyMember(PrivateTrainingBooking booking, String title) {
        notifications.send(members.selectById(booking.getMemberId()).getUserId(), "PRIVATE_TRAINING",
                title, slotDescription(booking));
    }

    private String slotDescription(PrivateTrainingBooking booking) {
        return "私教时段：" + booking.getTrainingDate() + " " + booking.getStartTime() + "–" + booking.getEndTime();
    }

    private PrivateTrainingVO toView(PrivateTrainingBooking booking) {
        return new PrivateTrainingVO(booking.getId(), booking.getMemberId(), booking.getCoachId(), booking.getCardId(),
                booking.getTrainingDate(), booking.getStartTime(), booking.getEndTime(), booking.getStatus(),
                booking.getTrainingGoal(), booking.getCoachRemark(), booking.getRating(), booking.getReviewComment(),
                booking.getCreatedAt(), booking.getUpdatedAt());
    }
}
