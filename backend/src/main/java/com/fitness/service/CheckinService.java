package com.fitness.service;

import com.fitness.common.enums.CheckinStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CheckinRequest;
import com.fitness.dto.PageRequest;
import com.fitness.vo.CheckinPageVO;
import com.fitness.vo.CheckinVO;
import java.time.LocalDate;

public interface CheckinService {
    /** 分页检索签到，并返回当前可见范围的在场人数。 */
    CheckinPageVO list(Long memberId, CheckinStatus status, LocalDate startDate, LocalDate endDate,
                       PageRequest page, LoginUser operator);

    /** 校验会员及可用卡，必要时扣减一次入场次数。 */
    CheckinVO checkIn(CheckinRequest request, LoginUser operator);

    /** 签退并按时间戳计算停留分钟数。 */
    CheckinVO checkOut(long id, LoginUser operator);
}
