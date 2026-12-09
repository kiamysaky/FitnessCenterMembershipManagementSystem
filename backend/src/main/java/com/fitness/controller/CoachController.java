package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.CoachStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.CoachRequest;
import com.fitness.service.CoachService;
import com.fitness.vo.CoachVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 教练档案查询与维护。 */
@RestController
@RequestMapping("/api/v1/coaches")
@SecurityRequirement(name = "bearerAuth")
public class CoachController {
    private final CoachService service;

    public CoachController(CoachService service) {
        this.service = service;
    }

    /** 查询在职教练或按状态筛选。 */
    @GetMapping
    public Result<List<CoachVO>> list(@RequestParam(required = false) CoachStatus status,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(status, operator));
    }

    /** 新建教练档案。 */
    @PostMapping
    @RequireRoles(Role.ADMIN)
    public Result<CoachVO> create(@Valid @RequestBody CoachRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.create(request, operator));
    }

    /** 更新教练档案。 */
    @PutMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    public Result<CoachVO> update(@PathVariable @Positive long id, @Valid @RequestBody CoachRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.update(id, request, operator));
    }
}
