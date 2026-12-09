package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PlanStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.CardPlanRequest;
import com.fitness.service.CardPlanService;
import com.fitness.vo.CardPlanVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 查询和维护六类卡种套餐。 */
@RestController
@RequestMapping("/api/v1/card-plans")
@SecurityRequirement(name = "bearerAuth")
public class CardPlanController {
    private final CardPlanService service;

    public CardPlanController(CardPlanService service) {
        this.service = service;
    }

    /** 按卡型和销售状态查询套餐。 */
    @GetMapping
    public Result<List<CardPlanVO>> list(@RequestParam(required = false) CardType cardType,
                                         @RequestParam(required = false) PlanStatus status,
                                         @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.list(cardType, status, operator));
    }

    /** 查询单个套餐。 */
    @GetMapping("/{id}")
    public Result<CardPlanVO> get(@PathVariable @Positive long id,
                                  @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.get(id, operator));
    }

    /** 新建套餐。 */
    @PostMapping
    @RequireRoles(Role.ADMIN)
    public Result<CardPlanVO> create(@Valid @RequestBody CardPlanRequest request,
                                     @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.create(request, operator));
    }

    /** 编辑套餐及上架状态。 */
    @PutMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    public Result<CardPlanVO> update(@PathVariable @Positive long id, @Valid @RequestBody CardPlanRequest request,
                                     @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.update(id, request, operator));
    }

    /** 删除未售套餐或下架已有历史持卡的套餐。 */
    @DeleteMapping("/{id}")
    @RequireRoles(Role.ADMIN)
    public Result<Void> delete(@PathVariable @Positive long id,
                               @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        service.delete(id, operator);
        return Result.ok(null);
    }
}
