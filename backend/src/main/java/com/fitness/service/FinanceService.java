package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.ConsumeRequest;
import com.fitness.dto.TransactionSearchRequest;
import com.fitness.vo.TransactionVO;

public interface FinanceService {
    /** 检索财务流水，会员只能访问本人流水。 */
    PageResult<TransactionVO> list(TransactionSearchRequest filter, LoginUser operator);

    /** 登记消费，按支付方式扣除储值余额并累加会员积分。 */
    TransactionVO consume(ConsumeRequest request, LoginUser operator);

    /** 审批全额退款，按原单支付方式执行回冲。 */
    TransactionVO refund(long id, String reason, LoginUser operator);
}
