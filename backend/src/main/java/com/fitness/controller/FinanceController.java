package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.ConsumeRequest;
import com.fitness.dto.ReasonRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.service.FinanceService;
import com.fitness.vo.TransactionVO;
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
import org.springframework.web.bind.annotation.RestController;

/** 消费收银、财务查询和退款审批。 */
@RestController
@RequestMapping("/api/v1/transactions")
@SecurityRequirement(name = "bearerAuth")
public class FinanceController {
    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    /** 按会员、日期、流水类型和支付方式查询账目。 */
    @GetMapping
    @RequireRoles({Role.ADMIN, Role.STAFF, Role.MEMBER})
    public Result<PageResult<TransactionVO>> list(@Valid @ModelAttribute TransactionSearchRequest filter,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(filter, operator));
    }

    /** 办理储值消费或商品器材租借收银。 */
    @PostMapping("/consume")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<TransactionVO> consume(@Valid @RequestBody ConsumeRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.consume(request, operator));
    }

    /** 审批退款并按原单支付方式回冲。 */
    @PostMapping("/{id}/refund")
    @RequireRoles(Role.ADMIN)
    public Result<TransactionVO> refund(@PathVariable @Positive long id,
            @Valid @RequestBody(required = false) ReasonRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.refund(id, request == null ? null : request.getReason(), operator));
    }
}
