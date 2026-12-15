package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.service.CoachService;
import com.fitness.vo.CoachProfileVO;
import com.fitness.vo.CoachStudentDetailVO;
import com.fitness.vo.CoachStudentSummaryVO;
import com.fitness.vo.CoachTodayOverviewVO;
import com.fitness.vo.CoachWorkbenchVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 教练工作台的排课、学员、个人档案和业绩。 */
@RestController
@RequestMapping("/api/v1/coach-workbench")
@SecurityRequirement(name = "bearerAuth")
@RequireRoles({Role.ADMIN, Role.COACH})
public class CoachWorkbenchController {
    private final CoachService service;

    public CoachWorkbenchController(CoachService service) {
        this.service = service;
    }

    /** 获取今日课程与所有待确认、待消课提醒。 */
    @GetMapping("/today")
    public Result<CoachTodayOverviewVO> today(@RequestParam(required = false) @Positive Long coachId,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.today(coachId, operator));
    }

    /** 查询个人中心的教练档案。 */
    @GetMapping("/profile")
    public Result<CoachProfileVO> profile(@RequestParam(required = false) @Positive Long coachId,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.profile(coachId, operator));
    }

    /** 查询名下学员与课包摘要。 */
    @GetMapping("/students")
    public Result<List<CoachStudentSummaryVO>> students(@RequestParam(required = false) @Positive Long coachId,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.students(coachId, operator));
    }

    /** 查询指定学员的持卡及授课记录。 */
    @GetMapping("/students/{memberId}")
    public Result<CoachStudentDetailVO> studentDetail(@PathVariable @Positive long memberId,
            @RequestParam(required = false) @Positive Long coachId,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.studentDetail(coachId, memberId, operator));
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
