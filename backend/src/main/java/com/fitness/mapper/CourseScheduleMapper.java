package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.CourseSchedule;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface CourseScheduleMapper extends BaseMapper<CourseSchedule> {
    String OVERLAP = """
            SELECT EXISTS(SELECT 1 FROM course_schedule
                WHERE status <> 'CANCELLED' AND schedule_date = #{day}
                  AND time(start_time) < time(#{end}) AND time(end_time) > time(#{start})
                  AND (#{id} IS NULL OR id <> #{id})
            """;

    @Select(OVERLAP + " AND coach_id = #{coachId})")
    boolean coachOverlaps(@Param("id") Long id, @Param("coachId") long coachId, @Param("day") String day,
                          @Param("start") String start, @Param("end") String end);

    @Select(OVERLAP + " AND room_name = #{room})")
    boolean roomOverlaps(@Param("id") Long id, @Param("room") String room, @Param("day") String day,
                         @Param("start") String start, @Param("end") String end);
}
