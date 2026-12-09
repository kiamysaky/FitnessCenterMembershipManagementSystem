package com.fitness.service;

import com.fitness.common.enums.CardType;
import com.fitness.common.enums.PlanStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CardPlanRequest;
import com.fitness.vo.CardPlanVO;
import java.util.List;

public interface CardPlanService {
    /** 查询适用于当前角色的套餐及销售状态。 */
    List<CardPlanVO> list(CardType cardType, PlanStatus status, LoginUser operator);

    /** 读取指定套餐。 */
    CardPlanVO get(long planId, LoginUser operator);

    /** 创建卡种套餐并校验与卡型对应的权益。 */
    CardPlanVO create(CardPlanRequest request, LoginUser operator);

    /** 编辑套餐，已发卡套餐须保持原卡型。 */
    CardPlanVO update(long planId, CardPlanRequest request, LoginUser operator);

    /** 删除未售套餐，已售套餐下架并保留历史关联。 */
    void delete(long planId, LoginUser operator);
}
