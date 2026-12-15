package com.fitness.vo;

import com.fitness.common.enums.StoreStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** 门店基础信息、在场人数与全店设备统计。 */
public record StoreVO(Long id, String storeCode, String storeName, String address, String businessHours,
                      String phone, Integer maxCapacity, String description, StoreStatus status,
                      long currentInGymCount, long totalEquipments, long availableEquipments,
                      long inUseEquipments, long maintenanceEquipments) {
    /** 占用率以全店设备总数为分母，维护设备不计为使用中。 */
    public BigDecimal getOccupancyRate() {
        if (totalEquipments == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return BigDecimal.valueOf(inUseEquipments).movePointRight(2)
                .divide(BigDecimal.valueOf(totalEquipments), 1, RoundingMode.HALF_UP);
    }
}
