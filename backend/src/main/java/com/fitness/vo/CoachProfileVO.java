package com.fitness.vo;

import com.fitness.common.enums.CoachStatus;
import java.math.BigDecimal;

/** 工作台个人资料，仅包含展示所需的账号和教练档案字段。 */
public record CoachProfileVO(long coachId, long userId, String username, String realName, String phone,
                             String coachNo, String specialty, String certification, BigDecimal hourlyRate,
                             String bio, BigDecimal avgRating, CoachStatus status) {
}
