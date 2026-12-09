package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.FeedbackStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.FeedbackReplyRequest;
import com.fitness.dto.FeedbackRequest;
import com.fitness.dto.PageRequest;
import com.fitness.service.OperationsService;
import com.fitness.vo.FeedbackVO;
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

/** 意见反馈、回复及关闭。 */
@RestController
@RequestMapping("/api/v1/feedbacks")
@SecurityRequirement(name = "bearerAuth")
public class FeedbackController {
    private final OperationsService service;

    public FeedbackController(OperationsService service) {
        this.service = service;
    }

    /** 按会员与状态检索意见反馈。 */
    @GetMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<PageResult<FeedbackVO>> list(@RequestParam(required = false) @Positive Long memberId,
            @RequestParam(required = false) FeedbackStatus status, @Valid @ModelAttribute PageRequest page,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.feedbacks(memberId, status, page, operator));
    }

    /** 会员提交一条意见反馈。 */
    @PostMapping
    @RequireRoles(Role.MEMBER)
    public Result<FeedbackVO> submit(@Valid @RequestBody FeedbackRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.submitFeedback(request, operator));
    }

    /** 回复待处理反馈或关闭已回复反馈。 */
    @PostMapping("/{id}/reply")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<FeedbackVO> reply(@PathVariable @Positive long id,
            @Valid @RequestBody FeedbackReplyRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.replyFeedback(id, request, operator));
    }
}
