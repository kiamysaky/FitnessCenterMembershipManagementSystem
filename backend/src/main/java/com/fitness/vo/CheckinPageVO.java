package com.fitness.vo;

import java.util.List;

/** 签到记录分页及可见范围内当前在场人数。 */
public final class CheckinPageVO {
    private final List<CheckinVO> records;
    private final long total;
    private final int pageNum;
    private final int pageSize;
    private final long activeInGymCount;

    public CheckinPageVO(List<CheckinVO> records, long total, int pageNum, int pageSize,
            long activeInGymCount) {
        this.records = records;
        this.total = total;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.activeInGymCount = activeInGymCount;
    }

    public List<CheckinVO> getRecords() {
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

    public long getActiveInGymCount() {
        return activeInGymCount;
    }
}
