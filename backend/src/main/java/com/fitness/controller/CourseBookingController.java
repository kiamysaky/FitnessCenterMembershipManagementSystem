package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.BookingStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.BookCourseRequest;
import com.fitness.dto.BookingActionRequest;
import com.fitness.dto.PageRequest;
import com.fitness.dto.ReasonRequest;
import com.fitness.service.CourseBookingService;
import com.fitness.vo.CourseBookingVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 团课预约、候补及签到核销。 */
@RestController
@RequestMapping("/api/v1/course-bookings")
@SecurityRequirement(name = "bearerAuth")
public class CourseBookingController {
    private final CourseBookingService service;

    public CourseBookingController(CourseBookingService service) {
        this.service = service;
    }

    /** 按排课或会员分页查询团课预约。 */
    @GetMapping
    public Result<PageResult<CourseBookingVO>> list(@RequestParam(required = false) @Positive Long scheduleId,
            @RequestParam(required = false) @Positive Long memberId,
            @RequestParam(required = false) BookingStatus status, @Valid @ModelAttribute PageRequest page,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(scheduleId, memberId, status, page, operator));
    }

    /** 提交团课预约或加入候补。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<CourseBookingVO> book(@Valid @RequestBody BookCourseRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.bookCourse(request, operator));
    }

    /** 取消团课预约，按候补顺序补位。 */
    @PostMapping("/{id}/cancel")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<CourseBookingVO> cancel(@PathVariable @Positive long id,
            @Valid @RequestBody(required = false) ReasonRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.cancelBooking(id, request == null ? null : request.getReason(), operator));
    }

    /** 对正式预约执行签到核销或缺席标记。 */
    @PostMapping("/{id}/checkin")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.COACH})
    public Result<CourseBookingVO> checkIn(@PathVariable @Positive long id,
            @Valid @RequestBody(required = false) BookingActionRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        BookingStatus action = request == null || request.getStatus() == null
                ? BookingStatus.CHECKED_IN : request.getStatus();
        return Result.ok(service.checkInBooking(id, action, operator));
    }
}
