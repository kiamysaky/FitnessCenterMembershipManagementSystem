package com.fitness.service.impl;

import com.fitness.common.BusinessTime;
import com.fitness.entity.SysNotification;
import com.fitness.mapper.SysNotificationMapper;
import org.springframework.stereotype.Component;

/** 将跨业务模块的站内提醒写入调用方事务。 */
@Component
class NotificationWriter {
    private final SysNotificationMapper notifications;
    private final BusinessTime time;

    NotificationWriter(SysNotificationMapper notifications, BusinessTime time) {
        this.notifications = notifications;
        this.time = time;
    }

    void send(long userId, String type, String title, String content) {
        SysNotification message = new SysNotification();
        message.setUserId(userId);
        message.setTitle(title);
        message.setContent(content);
        message.setBizType(type);
        message.setIsRead(false);
        message.setCreatedAt(time.now());
        notifications.insert(message);
    }
}
