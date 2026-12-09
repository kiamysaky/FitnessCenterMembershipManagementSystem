package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.RequireRoles;
import com.fitness.service.DashboardService;
import com.fitness.vo.DashboardOverviewVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 经营数据看板。 */
@RestController
@RequestMapping("/api/v1/dashboard")
@SecurityRequirement(name = "bearerAuth")
@RequireRoles({Role.ADMIN, Role.STAFF})
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    /** 查询经营指标、趋势、卡种分布和排行。 */
    @GetMapping("/overview")
    public Result<DashboardOverviewVO> overview() {
        return Result.ok(service.overview());
    }
}
