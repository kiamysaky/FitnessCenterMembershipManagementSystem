package com.fitness.mapper;

import java.math.BigDecimal;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CoachReportMapper {
    String GROUP_FILTER = """
            s.coach_id = #{coachId} AND s.status = 'FINISHED'
            AND s.schedule_date >= #{start} AND s.schedule_date < #{end}
            """;

    String PRIVATE_FILTER = """
            coach_id = #{coachId} AND status = 'COMPLETED'
            AND training_date >= #{start} AND training_date < #{end}
            """;

    @Select("SELECT COUNT(*) FROM course_schedule s WHERE " + GROUP_FILTER)
    long completedGroup(@Param("coachId") long coachId, @Param("start") String start, @Param("end") String end);

    @Select("SELECT COUNT(*) FROM private_training_booking WHERE " + PRIVATE_FILTER)
    long completedPrivate(@Param("coachId") long coachId, @Param("start") String start, @Param("end") String end);

    @Select("""
            SELECT COUNT(*) FROM course_booking b JOIN course_schedule s ON s.id = b.schedule_id
            WHERE b.status = 'CHECKED_IN' AND
            """ + GROUP_FILTER)
    long groupVisits(@Param("coachId") long coachId, @Param("start") String start, @Param("end") String end);

    @Select("SELECT ROUND(AVG(rating), 2) FROM private_training_booking WHERE " + PRIVATE_FILTER)
    BigDecimal monthlyRating(@Param("coachId") long coachId, @Param("start") String start, @Param("end") String end);
}
