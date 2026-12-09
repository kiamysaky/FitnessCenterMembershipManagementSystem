package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.common.enums.AnnouncementStatus;
import com.fitness.common.enums.FeedbackStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.AnnouncementRequest;
import com.fitness.dto.FeedbackReplyRequest;
import com.fitness.dto.FeedbackRequest;
import com.fitness.dto.PageRequest;
import com.fitness.vo.AnnouncementVO;
import com.fitness.vo.FeedbackVO;
import com.fitness.vo.NotificationPageVO;

public interface OperationsService {
    /** 分页读取按置顶及发布时间排序的场馆公告。 */
    PageResult<AnnouncementVO> announcements(AnnouncementStatus status, PageRequest page, LoginUser operator);

    AnnouncementVO createAnnouncement(AnnouncementRequest request, LoginUser operator);

    AnnouncementVO updateAnnouncement(long id, AnnouncementRequest request, LoginUser operator);

    void deleteAnnouncement(long id, LoginUser operator);

    /** 读取本人提醒、未读统计，并支持单条或全部标记已读。 */
    NotificationPageVO notifications(Boolean unreadOnly, PageRequest page, LoginUser operator);

    void readNotification(long id, LoginUser operator);

    void readAllNotifications(LoginUser operator);

    /** 按身份读取反馈，并处理提交、回复和关闭。 */
    PageResult<FeedbackVO> feedbacks(Long memberId, FeedbackStatus status, PageRequest page, LoginUser operator);

    FeedbackVO submitFeedback(FeedbackRequest request, LoginUser operator);

    FeedbackVO replyFeedback(long id, FeedbackReplyRequest request, LoginUser operator);
}
