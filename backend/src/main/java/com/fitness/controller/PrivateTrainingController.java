package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.common.enums.TrainingStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.PageRequest;
import com.fitness.dto.PrivateTrainingRequest;
import com.fitness.dto.TrainingCompleteRequest;
import com.fitness.dto.TrainingRateRequest;
import com.fitness.service.PrivateTrainingService;
import com.fitness.vo.PrivateTrainingVO;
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

/** 私教预约、核销和评价。 */
@RestController
@RequestMapping("/api/v1/private-trainings")
@SecurityRequirement(name = "bearerAuth")
public class PrivateTrainingController {
    private final PrivateTrainingService service;

    public PrivateTrainingController(PrivateTrainingService service) {
        this.service = service;
    }

    /** 按角色和教练、会员、时间、状态筛选预约记录。 */
    @GetMapping
    public Result<PageResult<PrivateTrainingVO>> list(@RequestParam(required = false) @Positive Long memberId,
            @RequestParam(required = false) @Positive Long coachId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) TrainingStatus status, @Valid @ModelAttribute PageRequest page,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(memberId, coachId, startDate, endDate, status, page, operator));
    }

    /** 发起一对一私教预约。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<PrivateTrainingVO> create(@Valid @RequestBody PrivateTrainingRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.create(request, operator));
    }

    /** 确认私教预约。 */
    @PostMapping("/{id}/confirm")
    @RequireRoles({Role.ADMIN, Role.COACH})
    public Result<PrivateTrainingVO> confirm(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.confirm(id, operator));
    }

    /** 完成私教核销，保存训练备注。 */
    @PostMapping("/{id}/complete")
    @RequireRoles({Role.ADMIN, Role.COACH})
    public Result<PrivateTrainingVO> complete(@PathVariable @Positive long id,
            @Valid @RequestBody(required = false) TrainingCompleteRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.complete(id, request == null ? null : request.getCoachRemark(), operator));
    }

    /** 取消尚未开始的预约。 */
    @PostMapping("/{id}/cancel")
    @RequireRoles({Role.ADMIN, Role.COACH, Role.MEMBER})
    public Result<PrivateTrainingVO> cancel(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.cancel(id, operator));
    }

    /** 会员提交一次课后星级评价。 */
    @PostMapping("/{id}/rate")
    @RequireRoles(Role.MEMBER)
    public Result<PrivateTrainingVO> rate(@PathVariable @Positive long id,
            @Valid @RequestBody TrainingRateRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.rate(id, request, operator));
    }
}
