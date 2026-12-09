package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.AnnouncementStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.AnnouncementRequest;
import com.fitness.dto.PageRequest;
import com.fitness.service.OperationsService;
import com.fitness.vo.AnnouncementVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 公告发布、置顶和查询。 */
@RestController
@RequestMapping("/api/v1/announcements")
@SecurityRequirement(name = "bearerAuth")
public class AnnouncementController {
    private final OperationsService service;

    public AnnouncementController(OperationsService service) {
        this.service = service;
    }

    /** 分页查询公告，置顶公告优先。 */
    @GetMapping
    public Result<PageResult<AnnouncementVO>> list(@RequestParam(required = false) AnnouncementStatus status,
            @Valid @ModelAttribute PageRequest page, @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.announcements(status, page, operator));
    }

    /** 发布公告或保存草稿。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<AnnouncementVO> create(@Valid @RequestBody AnnouncementRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.createAnnouncement(request, operator));
    }

    /** 编辑公告、置顶或切换发布状态。 */
    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<AnnouncementVO> update(@PathVariable @Positive long id,
            @Valid @RequestBody AnnouncementRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.updateAnnouncement(id, request, operator));
    }

    /** 删除公告。 */
    @DeleteMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<Void> delete(@PathVariable @Positive long id,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.deleteAnnouncement(id, operator);
        return Result.ok(null);
    }
}
