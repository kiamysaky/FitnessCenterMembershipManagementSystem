package com.fitness.vo;

import java.util.List;

/** 全店摘要及符合筛选条件的设备。 */
public record StoreEquipmentOverviewVO(StoreVO store, List<EquipmentVO> equipments) {
}
