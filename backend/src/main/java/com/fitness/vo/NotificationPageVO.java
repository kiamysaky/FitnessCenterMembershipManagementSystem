package com.fitness.vo;

import java.util.List;

/** 站内提醒分页及未读数。 */
public final class NotificationPageVO {
    private final List<NotificationVO> records;
    private final long total;
    private final int pageNum;
    private final int pageSize;
    private final long unreadCount;

    public NotificationPageVO(List<NotificationVO> records, long total, int pageNum, int pageSize,
            long unreadCount) {
        this.records = records;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.unreadCount = unreadCount;
    }

    public List<NotificationVO> getRecords() {
        return records;
    }

    public long getTotal() {
        return total;
    }

    public int getPageNum() {
        return pageNum;
    }

    public int getPageSize() {
        return pageSize;
    }

    public long getUnreadCount() {
        return unreadCount;
    }
}
