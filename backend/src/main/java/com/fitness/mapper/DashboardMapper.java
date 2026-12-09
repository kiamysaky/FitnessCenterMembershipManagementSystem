package com.fitness.mapper;

import com.fitness.vo.CardTypeShareVO;
import com.fitness.vo.CoachRankVO;
import com.fitness.vo.DashboardPointVO;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Arg;
import org.apache.ibatis.annotations.ConstructorArgs;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 按场馆本地日期聚合经营指标，金额先转整数分再求和。 */
public interface DashboardMapper {
    @ConstructorArgs({@Arg(column = "name", javaType = String.class), @Arg(column = "value", javaType = Long.class)})
    @Select("""
            SELECT substr(created_at, 1, #{labelLength}) AS name, COUNT(*) AS value
            FROM member_profile WHERE created_at >= #{start} AND created_at < #{end}
            GROUP BY 1 ORDER BY 1
            """)
    List<DashboardPointVO> newMembers(@Param("start") String start, @Param("end") String end,
                                     @Param("labelLength") int labelLength);

    @ConstructorArgs({@Arg(column = "name", javaType = String.class), @Arg(column = "value", javaType = Long.class)})
    @Select("""
            SELECT substr(created_at, 1, #{labelLength}) AS name,
                   SUM(CASE WHEN tx_type = 'REFUND' THEN -1 ELSE 1 END
                       * CAST(ROUND(amount * 100) AS INTEGER)) AS value
            FROM finance_transaction
            WHERE created_at >= #{start} AND created_at < #{end}
            GROUP BY 1 ORDER BY 1
            """)
    List<DashboardPointVO> revenue(@Param("start") String start, @Param("end") String end,
                                  @Param("labelLength") int labelLength);

    @ConstructorArgs({@Arg(column = "name", javaType = String.class), @Arg(column = "value", javaType = Long.class),
            @Arg(column = "revenue", javaType = BigDecimal.class)})
    @Select("""
            SELECT COALESCE(original_card.card_type, card.card_type) AS name,
                   SUM(CASE WHEN t.tx_type = 'OPEN_CARD' AND t.status = 'SUCCESS' THEN 1 ELSE 0 END) AS value,
                   SUM(CASE WHEN t.tx_type = 'REFUND' THEN -1 ELSE 1 END
                       * CAST(ROUND(t.amount * 100) AS INTEGER)) AS revenue
            FROM finance_transaction t
            LEFT JOIN member_card card ON card.id = t.card_id
            LEFT JOIN finance_transaction original ON original.id = t.ref_tx_id
            LEFT JOIN member_card original_card ON original_card.id = original.card_id
            WHERE t.tx_type IN ('OPEN_CARD', 'RENEW_CARD')
               OR (t.tx_type = 'REFUND' AND original.tx_type IN ('OPEN_CARD', 'RENEW_CARD'))
            GROUP BY 1
            """)
    List<CardTypeShareVO> cardSharesInCents();

    @ConstructorArgs({@Arg(column = "name", javaType = String.class), @Arg(column = "value", javaType = Long.class)})
    @Select("""
            SELECT c.course_name AS name, COUNT(*) AS value
            FROM course_booking b JOIN course_schedule s ON s.id = b.schedule_id
            JOIN course c ON c.id = s.course_id
            WHERE s.status <> 'CANCELLED' AND b.status IN ('BOOKED', 'CHECKED_IN', 'NO_SHOW')
            GROUP BY c.id ORDER BY value DESC, c.id LIMIT 5
            """)
    List<DashboardPointVO> popularCourses();

    @ConstructorArgs({@Arg(column = "name", javaType = String.class), @Arg(column = "value", javaType = BigDecimal.class),
            @Arg(column = "completed_lessons", javaType = Long.class)})
    @Select("""
            WITH lessons AS (
                SELECT coach_id, start_time, end_time FROM course_schedule
                WHERE status = 'FINISHED' AND schedule_date >= #{start} AND schedule_date < #{end}
                UNION ALL
                SELECT coach_id, start_time, end_time FROM private_training_booking
                WHERE status = 'COMPLETED' AND training_date >= #{start} AND training_date < #{end}
            )
            SELECT u.real_name AS name,
                   ROUND(SUM(strftime('%s', l.end_time) - strftime('%s', l.start_time)) / 3600.0, 2) AS value,
                   COUNT(*) AS completed_lessons
            FROM lessons l JOIN coach_profile c ON c.id = l.coach_id JOIN sys_user u ON u.id = c.user_id
            GROUP BY c.id ORDER BY value DESC, completed_lessons DESC, c.id LIMIT 5
            """)
    List<CoachRankVO> coachRanking(@Param("start") String start, @Param("end") String end);
}
