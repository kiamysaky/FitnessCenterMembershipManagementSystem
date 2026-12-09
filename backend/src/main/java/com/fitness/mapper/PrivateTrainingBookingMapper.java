package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.PrivateTrainingBooking;
import java.math.BigDecimal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface PrivateTrainingBookingMapper extends BaseMapper<PrivateTrainingBooking> {
    String OVERLAP = """
            SELECT EXISTS(SELECT 1 FROM private_training_booking
                WHERE status <> 'CANCELLED' AND training_date = #{day}
                  AND time(start_time) < time(#{end}) AND time(end_time) > time(#{start})
            """;

    @Select(OVERLAP + " AND coach_id = #{coachId})")
    boolean coachOverlaps(@Param("coachId") long coachId, @Param("day") String day,
                          @Param("start") String start, @Param("end") String end);

    @Select(OVERLAP + " AND member_id = #{memberId})")
    boolean memberOverlaps(@Param("memberId") long memberId, @Param("day") String day,
                           @Param("start") String start, @Param("end") String end);

    @Select("""
            SELECT COUNT(*) FROM private_training_booking WHERE card_id = #{cardId}
              AND (status = 'CONFIRMED'
                OR (status = 'PENDING' AND (training_date > #{day}
                  OR (training_date = #{day} AND time(start_time) > time(#{localTime})))))
            """)
    long reservedLessons(@Param("cardId") long cardId, @Param("day") String day, @Param("localTime") String localTime);

    @Select("""
            SELECT ROUND(AVG(rating), 2) FROM private_training_booking
            WHERE coach_id = #{coachId} AND status = 'COMPLETED' AND rating IS NOT NULL
            """)
    BigDecimal averageRating(long coachId);
}
