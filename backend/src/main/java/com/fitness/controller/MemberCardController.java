package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.CardReasonRequest;
import com.fitness.dto.OpenCardRequest;
import com.fitness.dto.RenewCardRequest;
import com.fitness.service.MemberCardService;
import com.fitness.vo.CardAlertVO;
import com.fitness.vo.MemberCardVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 会员卡台账、办卡、续费与状态操作入口。 */
@RestController
@RequestMapping("/api/v1/member-cards")
@SecurityRequirement(name = "bearerAuth")
public class MemberCardController {
    private final MemberCardService service;

    public MemberCardController(MemberCardService service) {
        this.service = service;
    }

    /** 查询权限范围内的会员持卡列表。 */
    @GetMapping
    public Result<List<MemberCardVO>> list(@RequestParam(required = false) @Positive Long memberId,
                                           @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(memberId, operator));
    }

    /** 为会员开卡并记录入账。 */
    @PostMapping("/open")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberCardVO> open(@Valid @RequestBody OpenCardRequest request,
                                     @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.openCard(request, operator));
    }

    /** 按卡型续期、充值或加次。 */
    @PostMapping("/{id}/renew")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberCardVO> renew(@PathVariable @Positive long id,
                                      @Valid @RequestBody RenewCardRequest request,
                                      @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.renewCard(id, request, operator));
    }

    /** 冻结有效会员卡。 */
    @PostMapping("/{id}/freeze")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberCardVO> freeze(@PathVariable @Positive long id,
                                       @Valid @RequestBody(required = false) CardReasonRequest reason,
                                       @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.freezeCard(id, reason == null ? null : reason.getReason(), operator));
    }

    /** 解冻会员卡并顺延有效期。 */
    @PostMapping("/{id}/unfreeze")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberCardVO> unfreeze(@PathVariable @Positive long id,
                                         @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.unfreezeCard(id, operator));
    }

    /** 挂失旧卡并返回继承权益的新卡。 */
    @PostMapping("/{id}/report-loss")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<MemberCardVO> reportLoss(@PathVariable @Positive long id,
                                           @Valid @RequestBody(required = false) CardReasonRequest reason,
                                           @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.reportLossAndReplace(id, reason == null ? null : reason.getReason(), operator));
    }

    /** 查询即将到期、余次低或余额低的会员卡。 */
    @GetMapping("/alerts")
    public Result<List<CardAlertVO>> alerts(@RequestParam(required = false) @Positive Long memberId,
                                            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.listAlerts(memberId, operator));
    }
}
