package com.fitness.controller;

import com.fitness.common.api.Result;
import com.fitness.common.enums.EquipmentStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.EquipmentStatusRequest;
import com.fitness.service.StoreService;
import com.fitness.vo.EquipmentVO;
import com.fitness.vo.StoreEquipmentOverviewVO;
import com.fitness.vo.StoreVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 已登录用户查询门店及设备，管理员和前台维护设备使用状态。 */
@RestController
@RequestMapping("/api/v1")
@SecurityRequirement(name = "bearerAuth")
public class StoreController {
    private final StoreService service;

    public StoreController(StoreService service) {
        this.service = service;
    }

    /** 门店列表及实时占用统计。 */
    @GetMapping("/stores")
    public Result<List<StoreVO>> list() {
        return Result.ok(service.list());
    }

    /** 按区域和状态筛选门店设备。 */
    @GetMapping("/stores/{id}/equipments")
    public Result<StoreEquipmentOverviewVO> equipments(@PathVariable @Positive long id,
            @RequestParam(required = false) String zoneName, @RequestParam(required = false) EquipmentStatus status) {
        return Result.ok(service.equipments(id, zoneName, status));
    }

    /** 切换设备状态并记录审计日志。 */
    @PatchMapping("/equipments/{id}/status")
    @RequireRoles({Role.ADMIN, Role.STAFF})
    public Result<EquipmentVO> updateStatus(@PathVariable @Positive long id,
            @Valid @RequestBody EquipmentStatusRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Result.ok(service.updateStatus(id, request, operator));
    }
}
