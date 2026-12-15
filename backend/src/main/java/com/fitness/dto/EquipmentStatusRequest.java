package com.fitness.dto;

import com.fitness.common.enums.EquipmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 后台切换设备状态，未提供备注时保留原备注。 */
public record EquipmentStatusRequest(
        @NotNull(message = "设备状态不能为空") EquipmentStatus status,
        @Size(max = 200, message = "设备备注不能超过 200 个字符") String remark) {
}
