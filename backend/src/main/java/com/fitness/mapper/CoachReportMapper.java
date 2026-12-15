package com.fitness.mapper;

import com.fitness.vo.CoachPendingReminderVO;
import com.fitness.vo.CoachStudentSummaryVO;
import com.fitness.vo.CourseBookingVO;
import com.fitness.vo.PrivateTrainingVO;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CoachReportMapper {
    /** 待办不受今日排课时间限制，团课只统计仍待签到的正式预约。 */
    @Select("""
            SELECT 'GROUP' AS type, s.id AS target_id, c.course_name AS title, s.schedule_date AS date,
                   s.start_time, s.end_time, s.room_name, s.status, COUNT(*) AS pending_count
            FROM course_schedule s JOIN course c ON c.id = s.course_id
            JOIN course_booking b ON b.schedule_id = s.id AND b.status = 'BOOKED'
            WHERE s.coach_id = #{coachId} AND s.status != 'CANCELLED'
            GROUP BY s.id
            UNION ALL
            SELECT 'PRIVATE', t.id, u.real_name || ' · ' || COALESCE(NULLIF(TRIM(t.training_goal), ''), '私教训练'),
                   t.training_date, t.start_time, t.end_time, NULL, t.status, 1
            FROM private_training_booking t JOIN member_profile m ON m.id = t.member_id
            JOIN sys_user u ON u.id = m.user_id
            WHERE t.coach_id = #{coachId} AND t.status IN ('PENDING', 'CONFIRMED')
            ORDER BY date, start_time, type, target_id
            """)
    List<CoachPendingReminderVO> pendingReminders(@Param("coachId") long coachId);

    /** 先按学员汇总授课次数，避免多张卡重复计数。主卡优先有效私教包，其次其他有效卡。 */
    @Select("""
            WITH lessons AS (
            """ + MemberProfileMapper.STUDENT_LESSONS + """
            ), students AS (
                SELECT member_id, SUM(completed) AS completed_count FROM lessons GROUP BY member_id
            ), cards AS (
                SELECT c.*,
                       c.status = 'ACTIVE' AND c.start_date <= #{today}
                       AND (c.end_date IS NULL OR c.end_date >= #{today})
                       AND (c.card_type NOT IN ('PRIVATE_PACKAGE', 'TIMES') OR c.remaining_times > 0) AS usable
                FROM member_card c JOIN students s ON s.member_id = c.member_id
            ), ranked AS (
                SELECT member_id, card_no, plan_id,
                       ROW_NUMBER() OVER (PARTITION BY member_id
                           ORDER BY usable DESC, (card_type = 'PRIVATE_PACKAGE') DESC, id DESC) AS position,
                       SUM(CASE WHEN usable AND card_type = 'PRIVATE_PACKAGE' THEN remaining_times ELSE 0 END)
                           OVER (PARTITION BY member_id) AS remaining
                FROM cards
            )
            SELECT m.id, m.member_no, u.real_name, u.phone, m.gender, m.level_name,
                   r.card_no, p.plan_name, COALESCE(r.remaining, 0), s.completed_count
            FROM students s JOIN member_profile m ON m.id = s.member_id JOIN sys_user u ON u.id = m.user_id
            LEFT JOIN ranked r ON r.member_id = m.id AND r.position = 1
            LEFT JOIN card_plan p ON p.id = r.plan_id
            ORDER BY m.id
            """)
    List<CoachStudentSummaryVO> students(@Param("coachId") long coachId, @Param("today") String today);

    /** 详情保留历史状态，按上课时间从近到远排列。 */
    @Select("""
            SELECT id, member_id, coach_id, card_id, training_date, start_time, end_time, status,
                   training_goal, coach_remark, rating, review_comment, created_at, updated_at
            FROM private_training_booking WHERE coach_id = #{coachId} AND member_id = #{memberId}
            ORDER BY training_date DESC, start_time DESC, id DESC
            """)
    List<PrivateTrainingVO> privateLessons(@Param("coachId") long coachId, @Param("memberId") long memberId);

    @Select("""
            SELECT b.id, b.schedule_id, b.member_id, b.status, b.booked_at, b.checked_in_at,
                   b.cancel_reason, b.updated_at, s.booked_count
            FROM course_booking b JOIN course_schedule s ON s.id = b.schedule_id
            WHERE s.coach_id = #{coachId} AND b.member_id = #{memberId}
            ORDER BY b.id DESC
            """)
    List<CourseBookingVO> groupBookings(@Param("coachId") long coachId, @Param("memberId") long memberId);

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
