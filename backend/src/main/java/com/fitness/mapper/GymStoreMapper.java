package com.fitness.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fitness.entity.GymStore;
import com.fitness.vo.StoreVO;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 一次聚合全店设备，保留尚未配置设备的门店。 */
public interface GymStoreMapper extends BaseMapper<GymStore> {
    /** 签到记录尚无门店字段，统一归入 1 号主店，避免多家门店重复统计。 */
    @Select("""
            <script>
            SELECT s.id, s.store_code, s.store_name, s.address, s.business_hours, s.phone,
                   s.max_capacity, s.description, s.status,
                   CASE WHEN s.id = 1 THEN (SELECT COUNT(*) FROM checkin_record WHERE status = 'IN_GYM')
                        ELSE 0 END AS current_in_gym_count,
                   COUNT(e.id) AS total_equipments,
                   COUNT(*) FILTER (WHERE e.status = 'AVAILABLE') AS available_equipments,
                   COUNT(*) FILTER (WHERE e.status = 'IN_USE') AS in_use_equipments,
                   COUNT(*) FILTER (WHERE e.status = 'MAINTENANCE') AS maintenance_equipments
            FROM gym_store s LEFT JOIN gym_equipment e ON e.store_id = s.id
            <if test="storeId != null">WHERE s.id = #{storeId}</if>
            GROUP BY s.id ORDER BY s.id
            </script>
            """)
    List<StoreVO> summaries(@Param("storeId") Long storeId);
}
