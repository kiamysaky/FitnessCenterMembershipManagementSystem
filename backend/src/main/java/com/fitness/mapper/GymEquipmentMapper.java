package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.GymEquipment;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/** 门店设备明细与状态维护。 */
public interface GymEquipmentMapper extends BaseMapper<GymEquipment> {
    /** 签到统一归入 1 号主店，按设备 ID 降序释放超出剩余在场人数的设备。 */
    @Update("""
            UPDATE gym_equipment SET status = 'AVAILABLE', updated_at = #{now}
            WHERE id IN (
                SELECT id FROM gym_equipment WHERE store_id = 1 AND status = 'IN_USE'
                ORDER BY id DESC
                LIMIT (SELECT MAX(0, COUNT(*) - #{remaining}) FROM gym_equipment
                       WHERE store_id = 1 AND status = 'IN_USE')
            )
            """)
    int releaseExcessInMainStore(@Param("remaining") long remaining, @Param("now") String now);
}
