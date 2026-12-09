package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.common.enums.BookingStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.BookCourseRequest;
import com.fitness.dto.PageRequest;
import com.fitness.vo.CourseBookingVO;

public interface CourseBookingService {
    /** 按登录身份与筛选条件分页读取预约。 */
    PageResult<CourseBookingVO> list(Long scheduleId, Long memberId, BookingStatus status,
                                     PageRequest page, LoginUser operator);

    /** 核验会员和容量后确认预约或加入候补。 */
    CourseBookingVO bookCourse(BookCourseRequest request, LoginUser operator);

    /** 取消预约，并在释放正式名额时自动递补。 */
    CourseBookingVO cancelBooking(long id, String reason, LoginUser operator);

    /** 由前台或授课教练签到核销或标记缺席。 */
    CourseBookingVO checkInBooking(long id, BookingStatus status, LoginUser operator);
}
