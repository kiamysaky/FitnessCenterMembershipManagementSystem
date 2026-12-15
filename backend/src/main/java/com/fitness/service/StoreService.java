package com.fitness.service;

import com.fitness.common.enums.EquipmentStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.EquipmentStatusRequest;
import com.fitness.vo.EquipmentVO;
import com.fitness.vo.StoreEquipmentOverviewVO;
import com.fitness.vo.StoreVO;
import java.util.List;

/** 门店与设备占用管理。 */
public interface StoreService {
    /** 按门店编号汇总在场人数和设备状态。 */
    List<StoreVO> list();

    /** 查询指定门店的整体情况和筛选后的设备列表。 */
    StoreEquipmentOverviewVO equipments(long storeId, String zoneName, EquipmentStatus status);

    /** 更新设备状态并记录经办人和状态变化。 */
    EquipmentVO updateStatus(long id, EquipmentStatusRequest request, LoginUser operator);
}
