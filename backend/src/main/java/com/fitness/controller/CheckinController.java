package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.CheckinStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.CheckinRequest;
import com.fitness.dto.PageRequest;
import com.fitness.service.CheckinService;
import com.fitness.vo.CheckinPageVO;
import com.fitness.vo.CheckinVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 入场签到、签退及在场统计。 */
@RestController
@RequestMapping("/api/v1/checkins")
@SecurityRequirement(name = "bearerAuth")
public class CheckinController {
    private final CheckinService service;

    public CheckinController(CheckinService service) {
        this.service = service;
    }

    /** 分页检索签到并返回在场人数。 */
    @GetMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<CheckinPageVO> list(@RequestParam(required = false) @Positive Long memberId,
            @RequestParam(required = false) CheckinStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Valid @ModelAttribute PageRequest page, @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(memberId, status, startDate, endDate, page, operator));
    }

    /** 前台办理入场，会员可空请求体自助签到。 */
    @PostMapping("/in")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<CheckinVO> checkIn(@Valid @RequestBody(required = false) CheckinRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.checkIn(request, operator));
    }

    /** 签退并返回停留时长。 */
    @PostMapping("/{id}/out")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<CheckinVO> checkOut(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.checkOut(id, operator));
    }
}
