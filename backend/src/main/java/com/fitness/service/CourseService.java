package com.fitness.service;

import com.fitness.common.enums.CourseStatus;
import com.fitness.common.enums.ScheduleStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CourseRequest;
import com.fitness.dto.ScheduleRequest;
import com.fitness.vo.CourseScheduleVO;
import com.fitness.vo.CourseVO;
import com.fitness.vo.ScheduleConsumeVO;
import java.time.LocalDate;
import java.util.List;

public interface CourseService {
    /** 查询团课课程库。 */
    List<CourseVO> listCourses(String category, CourseStatus status, LoginUser operator);

    /** 新建、编辑及删除课程库条目。 */
    CourseVO createCourse(CourseRequest request, LoginUser operator);

    CourseVO updateCourse(long id, CourseRequest request, LoginUser operator);

    void deleteCourse(long id, LoginUser operator);

    /** 按时段、教练和课程读取排课及出勤统计。 */
    List<CourseScheduleVO> listSchedules(Long courseId, Long coachId, LocalDate startDate,
                                         LocalDate endDate, ScheduleStatus status);

    /** 保存排课并防止教练和教室时段冲突。 */
    CourseScheduleVO createSchedule(ScheduleRequest request, LoginUser operator);

    CourseScheduleVO updateSchedule(long id, ScheduleRequest request, LoginUser operator);

    void deleteSchedule(long id, LoginUser operator);

    /** 批量核销指定团课场次的正式预约。 */
    ScheduleConsumeVO consumeCheckin(long id, LoginUser operator);
}
