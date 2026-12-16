package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.enums.EquipmentStatus;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.EquipmentStatusRequest;
import com.fitness.entity.GymEquipment;
import com.fitness.mapper.GymEquipmentMapper;
import com.fitness.mapper.GymStoreMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.StoreService;
import com.fitness.vo.EquipmentVO;
import com.fitness.vo.StoreEquipmentOverviewVO;
import com.fitness.vo.StoreVO;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 统一门店列表和设备明细页的实时统计口径。 */
@Service
public class StoreServiceImpl implements StoreService {
    private final GymStoreMapper stores;
    private final GymEquipmentMapper equipment;
    private final AuditLogService audit;
    private final BusinessTime time;

    public StoreServiceImpl(GymStoreMapper stores, GymEquipmentMapper equipment, AuditLogService audit,
                            BusinessTime time) {
        this.stores = stores;
        this.equipment = equipment;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public List<StoreVO> list() {
        return stores.summaries(null);
    }

    @Override
    @Transactional(readOnly = true)
    public StoreEquipmentOverviewVO equipments(long storeId, String zoneName, EquipmentStatus status) {
        // 同一事务内读取摘要和明细，筛选条件只应用于明细。
        StoreVO store = requireStore(storeId);
        String zone = zoneName == null ? "" : zoneName.strip();
        List<EquipmentVO> items = equipment.selectList(Wrappers.<GymEquipment>lambdaQuery()
                .eq(GymEquipment::getStoreId, storeId)
                .eq(!zone.isEmpty(), GymEquipment::getZoneName, zone)
                .eq(status != null, GymEquipment::getStatus, status)
                .orderByAsc(GymEquipment::getId))
                .stream().map(this::toView).toList();
        return new StoreEquipmentOverviewVO(store, items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EquipmentVO updateStatus(long id, EquipmentStatusRequest request, LoginUser operator) {
        GymEquipment item = equipment.selectById(id);
        if (item == null) {
            throw BusinessException.notFound("设备不存在");
        }
        EquipmentStatus previous = item.getStatus();
        if (request.status() == EquipmentStatus.IN_USE && previous != EquipmentStatus.IN_USE) {
            StoreVO store = requireStore(item.getStoreId());
            if (store.inUseEquipments() + 1 > store.currentInGymCount()) {
                throw BusinessException.badRequest("当前门店实时在场人数不足，使用中设备数不能超过实时在场人数");
            }
        }
        item.setStatus(request.status());
        if (request.remark() != null) {
            item.setRemark(request.remark().strip());
        }
        item.setUpdatedAt(time.now());
        equipment.updateById(item);
        audit.record(operator, "STORE", "EQUIPMENT_STATUS",
                "设备 " + item.getEquipmentCode() + " 状态由 " + previous + " 更新为 " + item.getStatus());
        return toView(item);
    }

    private StoreVO requireStore(long storeId) {
        return stores.summaries(storeId).stream().findFirst()
                .orElseThrow(() -> BusinessException.notFound("门店不存在"));
    }

    private EquipmentVO toView(GymEquipment item) {
        return new EquipmentVO(item.getId(), item.getStoreId(), item.getEquipmentCode(), item.getEquipmentName(),
                item.getZoneName(), item.getStatus(), item.getRemark(), item.getUpdatedAt());
    }
}
