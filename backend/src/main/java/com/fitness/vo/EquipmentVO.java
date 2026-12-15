package com.fitness.vo;

import com.fitness.common.enums.EquipmentStatus;

/** 单台设备的所属门店、分区和最新状态。 */
public record EquipmentVO(Long id, Long storeId, String equipmentCode, String equipmentName,
                          String zoneName, EquipmentStatus status, String remark, String updatedAt) {
}
