package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.BodyMetricRequest;
import com.fitness.dto.CreateMemberRequest;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.MemberStatusRequest;
import com.fitness.dto.UpdateMemberRequest;
import com.fitness.service.MemberService;
import com.fitness.vo.BodyMetricVO;
import com.fitness.vo.MemberVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 会员档案维护及体测历史入口。 */
@RestController
@RequestMapping("/api/v1/members")
@SecurityRequirement(name = "bearerAuth")
public class MemberController {
    private final MemberService service;

    public MemberController(MemberService service) {
        this.service = service;
    }

    /** 分页检索会员，教练只查看名下学员。 */
    @GetMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.COACH})
    public Result<PageResult<MemberVO>> search(@Valid @ParameterObject @ModelAttribute MemberSearchRequest request,
                                                @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.search(request, operator));
    }

    /** 为会员创建关联账号与档案。 */
    @PostMapping
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberVO> create(@Valid @RequestBody CreateMemberRequest request,
                                   @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.create(request, operator));
    }

    /** 读取会员档案，教练限名下学员，会员限本人。 */
    @GetMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.COACH, Role.MEMBER})
    public Result<MemberVO> get(@PathVariable @Positive long id,
                                @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.get(id, operator));
    }

    /** 编辑会员档案。 */
    @PutMapping("/{id}")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberVO> update(@PathVariable @Positive long id, @Valid @RequestBody UpdateMemberRequest request,
                                   @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.update(id, request, operator));
    }

    /** 变更会员状态。 */
    @PatchMapping("/{id}/status")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberVO> changeStatus(@PathVariable @Positive long id, @Valid @RequestBody MemberStatusRequest request,
                                         @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.changeStatus(id, request.getStatus(), operator));
    }

    /** 按日期返回用于趋势图的体测历史。 */
    @GetMapping("/{id}/body-metrics")
    public Result<List<BodyMetricVO>> listMetrics(@PathVariable @Positive long id,
                                                 @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.listMetrics(id, operator));
    }

    /** 录入体测，由服务端自动计算 BMI。 */
    @PostMapping("/{id}/body-metrics")
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.COACH})
    public Result<BodyMetricVO> addMetric(@PathVariable @Positive long id, @Valid @RequestBody BodyMetricRequest request,
                                          @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.addMetric(id, request, operator));
    }
}
