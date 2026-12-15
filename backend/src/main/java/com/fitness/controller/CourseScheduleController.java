package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.ScheduleStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.ScheduleRequest;
import com.fitness.service.CourseService;
import com.fitness.vo.CourseScheduleVO;
import com.fitness.vo.ScheduleConsumeVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 周排课维护与出勤查询。 */
@RestController
@RequestMapping("/api/v1/schedules")
@SecurityRequirement(name = "bearerAuth")
public class CourseScheduleController {
    private final CourseService service;

    public CourseScheduleController(CourseService service) {
        this.service = service;
    }

    /** 查询指定日期范围的排课、名额和出勤。 */
    @GetMapping
    public Result<List<CourseScheduleVO>> list(@RequestParam(required = false) @Positive Long courseId,
            @RequestParam(required = false) @Positive Long coachId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) ScheduleStatus status) {
        return Result.ok(service.listSchedules(courseId, coachId, startDate, endDate, status));
    }

    /** 新建排课并校验时段冲突。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<CourseScheduleVO> create(@Valid @RequestBody ScheduleRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.createSchedule(request, operator));
    }

    /** 调整场次、状态或容量。 */
    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<CourseScheduleVO> update(@PathVariable @Positive long id,
            @Valid @RequestBody ScheduleRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.updateSchedule(id, request, operator));
    }

    /** 一键签到该场次尚未核销的正式预约。 */
    @PostMapping("/{id}/consume-checkin")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.COACH})
    public Result<ScheduleConsumeVO> consumeCheckin(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.consumeCheckin(id, operator));
    }

    /** 取消排课并处理关联预约。 */
    @DeleteMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<Void> delete(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.deleteSchedule(id, operator);
        return Result.ok(null);
    }
}
