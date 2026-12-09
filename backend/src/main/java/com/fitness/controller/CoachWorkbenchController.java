package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.service.CoachService;
import com.fitness.vo.CoachWorkbenchVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 教练工作台周排班和月度业绩。 */
@RestController
@RequestMapping("/api/v1/coach-workbench")
@SecurityRequirement(name = "bearerAuth")
@RequireRoles({Role.ADMIN, Role.COACH})
public class CoachWorkbenchController {
    private final CoachService service;

    public CoachWorkbenchController(CoachService service) {
        this.service = service;
    }

    /** 读取名下学员、周排班及月度授课指标。 */
    @GetMapping("/summary")
    public Result<CoachWorkbenchVO> summary(@RequestParam(required = false) @Positive Long coachId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @RequestParam(required = false) YearMonth month,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.summary(coachId, weekStart, month, operator));
    }
}
