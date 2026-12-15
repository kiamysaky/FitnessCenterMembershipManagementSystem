package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.entity.MemberProfile;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface MemberProfileMapper extends BaseMapper<MemberProfile> {
    /** 工作台档案还覆盖待确认私教和候补团课，体测、原有台账沿用原归属规则。 */
    String STUDENT_LESSONS = """
            SELECT member_id, status = 'COMPLETED' AS completed FROM private_training_booking
            WHERE coach_id = #{coachId} AND status IN ('PENDING', 'CONFIRMED', 'COMPLETED')
            UNION ALL
            SELECT b.member_id, b.status = 'CHECKED_IN' FROM course_booking b
            JOIN course_schedule s ON s.id = b.schedule_id
            WHERE s.coach_id = #{coachId} AND s.status != 'CANCELLED' AND b.status != 'CANCELLED'
            """;

    @Select("SELECT EXISTS(SELECT 1 FROM (" + STUDENT_LESSONS + ") WHERE member_id = #{memberId})")
    boolean isWorkbenchStudent(@Param("memberId") long memberId, @Param("coachId") long coachId);

    String COACH_MEMBERS = """
            SELECT member_id FROM private_training_booking
            WHERE coach_id = #{coachId} AND status IN ('CONFIRMED', 'COMPLETED')
            UNION
            SELECT b.member_id FROM course_booking b JOIN course_schedule s ON s.id = b.schedule_id
            WHERE s.coach_id = #{coachId} AND s.status != 'CANCELLED'
              AND b.status IN ('BOOKED', 'CHECKED_IN', 'NO_SHOW')
            """;

    String SEARCH_FILTER = """
            FROM member_profile m JOIN sys_user u ON u.id = m.user_id
            <where>
                <if test="filter.keyword != null and !filter.keyword.isBlank()">
                    AND (instr(u.real_name, #{filter.keyword}) > 0 OR instr(u.phone, #{filter.keyword}) > 0
                         OR instr(m.member_no, #{filter.keyword}) > 0)
                </if>
                <if test="filter.realName != null and !filter.realName.isBlank()">
                    AND instr(u.real_name, #{filter.realName}) > 0
                </if>
                <if test="filter.phone != null and !filter.phone.isBlank()">
                    AND instr(u.phone, #{filter.phone}) > 0
                </if>
                <if test="filter.memberNo != null and !filter.memberNo.isBlank()">
                    AND instr(m.member_no, #{filter.memberNo}) > 0
                </if>
                <if test="filter.status != null">AND m.status = #{filter.status}</if>
                <if test="coachId != null">AND m.id IN (
            """ + COACH_MEMBERS + """
                )</if>
            </where>
            """;

    @Select("SELECT EXISTS(SELECT 1 WHERE #{memberId} IN (" + COACH_MEMBERS + "))")
    boolean isAssignedToCoach(@Param("memberId") long memberId, @Param("coachId") long coachId);

    @Select(COACH_MEMBERS + " ORDER BY member_id")
    List<Long> findAssignedMemberIds(@Param("coachId") long coachId);

    @Select("""
            SELECT m.id FROM member_profile m JOIN sys_user u ON u.id = m.user_id
            WHERE m.member_no = #{keyword} OR u.phone = #{keyword}
            ORDER BY CASE WHEN m.member_no = #{keyword} THEN 0 ELSE 1 END, m.id
            LIMIT 1
            """)
    Long findByCheckinKeyword(String keyword);

    @Select("<script>SELECT COUNT(*) " + SEARCH_FILTER + "</script>")
    long countMatching(@Param("filter") MemberSearchRequest filter, @Param("coachId") Long coachId);

    @Select("<script>SELECT m.* " + SEARCH_FILTER
            + " ORDER BY m.id DESC LIMIT #{filter.pageSize} OFFSET #{offset}</script>")
    List<MemberProfile> findMatching(@Param("filter") MemberSearchRequest filter,
                                     @Param("coachId") Long coachId, @Param("offset") long offset);
}
