package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.PageRequest;
import com.fitness.service.OperationsService;
import com.fitness.vo.NotificationPageVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 当前用户的站内通知。 */
@RestController
@RequestMapping("/api/v1/notifications")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {
    private final OperationsService service;

    public NotificationController(OperationsService service) {
        this.service = service;
    }

    /** 分页返回站内提醒及未读数量。 */
    @GetMapping
    public Result<NotificationPageVO> list(@RequestParam(required = false) Boolean unreadOnly,
            @Valid @ModelAttribute PageRequest page, @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.notifications(unreadOnly, page, operator));
    }

    /** 将本人的一条通知标记已读。 */
    @PatchMapping("/{id}/read")
    public Result<Void> read(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.readNotification(id, operator);
        return Result.ok(null);
    }

    /** 将本人的全部通知标记已读。 */
    @PatchMapping("/read-all")
    public Result<Void> readAll(@RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.readAllNotifications(operator);
        return Result.ok(null);
    }
}
