package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.AnnouncementStatus;
import com.fitness.common.enums.CardAlertType;
import com.fitness.common.enums.FeedbackStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.AnnouncementRequest;
import com.fitness.dto.FeedbackReplyRequest;
import com.fitness.dto.FeedbackRequest;
import com.fitness.dto.PageRequest;
import com.fitness.entity.Announcement;
import com.fitness.entity.FeedbackRecord;
import com.fitness.entity.SysNotification;
import com.fitness.mapper.AnnouncementMapper;
import com.fitness.mapper.FeedbackRecordMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.mapper.SysNotificationMapper;
import com.fitness.service.MemberCardService;
import com.fitness.service.OperationsService;
import com.fitness.vo.AnnouncementVO;
import com.fitness.vo.FeedbackVO;
import com.fitness.vo.NotificationPageVO;
import com.fitness.vo.NotificationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 提供场馆公告、个人提醒和会员意见反馈。 */
@Service
public class OperationsServiceImpl implements OperationsService {
    private final AnnouncementMapper announcements;
    private final SysNotificationMapper notifications;
    private final FeedbackRecordMapper feedbacks;
    private final MemberProfileMapper members;
    private final MemberCardService memberCards;
    private final NotificationWriter notificationWriter;
    private final MemberAccess access;
    private final BusinessTime time;

    public OperationsServiceImpl(AnnouncementMapper announcements, SysNotificationMapper notifications,
                                 FeedbackRecordMapper feedbacks, MemberProfileMapper members, MemberCardService memberCards,
                                 NotificationWriter notificationWriter, MemberAccess access, BusinessTime time) {
        this.announcements = announcements;
        this.notifications = notifications;
        this.feedbacks = feedbacks;
        this.members = members;
        this.memberCards = memberCards;
        this.notificationWriter = notificationWriter;
        this.access = access;
        this.time = time;
    }

    @Override
    public PageResult<AnnouncementVO> announcements(AnnouncementStatus status, PageRequest page, LoginUser operator) {
        AnnouncementStatus visible = operator.getRole() == Role.ADMIN || operator.getRole() == Role.STAFF
                ? status : AnnouncementStatus.PUBLISHED;
        return PageQueries.fetch(announcements, Wrappers.<Announcement>lambdaQuery()
                .eq(visible != null, Announcement::getStatus, visible)
                .orderByDesc(Announcement::getPinned, Announcement::getPublishedAt, Announcement::getId),
                page, this::toAnnouncementView);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO createAnnouncement(AnnouncementRequest request, LoginUser operator) {
        Announcement announcement = new Announcement();
        announcement.setAuthorId(operator.getUserId());
        announcement.setStatus(AnnouncementStatus.PUBLISHED);
        applyAnnouncement(announcement, request);
        announcements.insert(announcement);
        return toAnnouncementView(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO updateAnnouncement(long id, AnnouncementRequest request, LoginUser operator) {
        Announcement announcement = requireAnnouncement(id);
        applyAnnouncement(announcement, request);
        announcements.updateById(announcement);
        return toAnnouncementView(announcement);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnouncement(long id, LoginUser operator) {
        requireAnnouncement(id);
        announcements.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public NotificationPageVO notifications(Boolean unreadOnly, PageRequest page, LoginUser operator) {
        syncExpiryReminders(operator);
        long owner = operator.getUserId();
        long unread = notifications.selectCount(Wrappers.<SysNotification>lambdaQuery()
                .eq(SysNotification::getUserId, owner).eq(SysNotification::getIsRead, false));
        PageResult<NotificationVO> result = PageQueries.fetch(notifications, Wrappers.<SysNotification>lambdaQuery()
                .eq(SysNotification::getUserId, owner)
                .eq(Boolean.TRUE.equals(unreadOnly), SysNotification::getIsRead, false)
                .orderByDesc(SysNotification::getCreatedAt, SysNotification::getId), page, this::toNotificationView);
        return new NotificationPageVO(result.getRecords(), result.getTotal(), result.getPageNum(), result.getPageSize(), unread);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void readNotification(long id, LoginUser operator) {
        SysNotification message = notifications.selectById(id);
        if (message == null) {
            throw BusinessException.notFound("站内提醒不存在");
        }
        if (message.getUserId() != operator.getUserId()) {
            throw BusinessException.forbidden("无权操作其他用户的站内提醒");
        }
        if (!message.getIsRead()) {
            message.setIsRead(true);
            notifications.updateById(message);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void readAllNotifications(LoginUser operator) {
        syncExpiryReminders(operator);
        notifications.update(null, Wrappers.<SysNotification>lambdaUpdate()
                .eq(SysNotification::getUserId, operator.getUserId()).eq(SysNotification::getIsRead, false)
                .set(SysNotification::getIsRead, true));
    }

    @Override
    public PageResult<FeedbackVO> feedbacks(Long memberId, FeedbackStatus status, PageRequest page, LoginUser operator) {
        Long owner = access.scopeMember(memberId, operator);
        return PageQueries.fetch(feedbacks, Wrappers.<FeedbackRecord>lambdaQuery()
                .eq(owner != null, FeedbackRecord::getMemberId, owner)
                .eq(status != null, FeedbackRecord::getStatus, status)
                .orderByDesc(FeedbackRecord::getCreatedAt, FeedbackRecord::getId), page, this::toFeedbackView);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FeedbackVO submitFeedback(FeedbackRequest request, LoginUser operator) {
        Long owner = access.scopeMember(null, operator);
        FeedbackRecord feedback = new FeedbackRecord();
        feedback.setMemberId(owner);
        feedback.setCategory(request.getCategory().trim());
        feedback.setTitle(request.getTitle().trim());
        feedback.setContent(request.getContent().trim());
        feedback.setStatus(FeedbackStatus.PENDING);
        feedback.setCreatedAt(time.now());
        feedbacks.insert(feedback);
        return toFeedbackView(feedback);
    }

    /** 回复后才可关闭，保留首次回复人、内容和时间。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FeedbackVO replyFeedback(long id, FeedbackReplyRequest request, LoginUser operator) {
        FeedbackRecord feedback = feedbacks.selectById(id);
        if (feedback == null) {
            throw BusinessException.notFound("意见反馈不存在");
        }
        FeedbackStatus target = request.getStatus() == null ? FeedbackStatus.REPLIED : request.getStatus();
        if (target == FeedbackStatus.CLOSED && feedback.getStatus() == FeedbackStatus.REPLIED) {
            feedback.setStatus(FeedbackStatus.CLOSED);
        } else if (target == FeedbackStatus.REPLIED && feedback.getStatus() == FeedbackStatus.PENDING) {
            if (request.getReplyContent() == null || request.getReplyContent().isBlank()) {
                throw new BusinessException("回复内容不能为空");
            }
            feedback.setReplyContent(request.getReplyContent().trim());
            feedback.setRepliedBy(operator.getUserId());
            feedback.setRepliedAt(time.now());
            feedback.setStatus(FeedbackStatus.REPLIED);
            notificationWriter.send(members.selectById(feedback.getMemberId()).getUserId(), "FEEDBACK_REPLY",
                    "意见反馈已回复", "您的反馈「" + feedback.getTitle() + "」已收到回复。");
        } else {
            throw new BusinessException("当前反馈状态不允许执行此操作");
        }
        feedbacks.updateById(feedback);
        return toFeedbackView(feedback);
    }

    /** 打开收件箱时补发进入预警窗口的续费提醒，每张卡每个到期日仅发送一次。 */
    private void syncExpiryReminders(LoginUser operator) {
        if (operator.getRole() != Role.MEMBER || operator.getMemberId() == null) {
            return;
        }
        memberCards.listAlerts(null, operator).stream()
                .filter(alert -> alert.getAlertTypes().contains(CardAlertType.EXPIRING_SOON)).forEach(alert -> {
                    String content = "您的会员卡 " + alert.getCardNo() + " 将于 " + alert.getEndDate() + " 到期，请及时续费。";
                    if (!notifications.exists(Wrappers.<SysNotification>lambdaQuery()
                            .eq(SysNotification::getUserId, operator.getUserId())
                            .eq(SysNotification::getBizType, "CARD_EXPIRING")
                            .eq(SysNotification::getContent, content))) {
                        notificationWriter.send(operator.getUserId(), "CARD_EXPIRING", "会员卡即将到期", content);
                    }
                });
    }

    private void applyAnnouncement(Announcement announcement, AnnouncementRequest request) {
        String now = time.now();
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent());
        announcement.setPinned(request.getPinned());
        if (request.getStatus() != null) {
            announcement.setStatus(request.getStatus());
        }
        if (announcement.getStatus() == AnnouncementStatus.DRAFT) {
            announcement.setPublishedAt(null);
        } else if (announcement.getPublishedAt() == null) {
            announcement.setPublishedAt(now);
        }
        announcement.setUpdatedAt(now);
    }

    private Announcement requireAnnouncement(long id) {
        Announcement row = announcements.selectById(id);
        if (row == null) {
            throw BusinessException.notFound("场馆公告不存在");
        }
        return row;
    }

    private AnnouncementVO toAnnouncementView(Announcement row) {
        return new AnnouncementVO(row.getId(), row.getTitle(), row.getContent(), row.getPinned(), row.getStatus(),
                row.getAuthorId(), row.getPublishedAt(), row.getUpdatedAt());
    }

    private NotificationVO toNotificationView(SysNotification row) {
        return new NotificationVO(row.getId(), row.getUserId(), row.getTitle(), row.getContent(), row.getBizType(),
                row.getIsRead(), row.getCreatedAt());
    }

    private FeedbackVO toFeedbackView(FeedbackRecord row) {
        return new FeedbackVO(row.getId(), row.getMemberId(), row.getCategory(), row.getTitle(), row.getContent(),
                row.getStatus(), row.getReplyContent(), row.getRepliedBy(), row.getRepliedAt(), row.getCreatedAt());
    }
}
