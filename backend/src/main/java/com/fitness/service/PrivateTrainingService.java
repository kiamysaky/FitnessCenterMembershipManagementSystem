package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.common.enums.TrainingStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.PageRequest;
import com.fitness.dto.PrivateTrainingRequest;
import com.fitness.dto.TrainingRateRequest;
import com.fitness.vo.PrivateTrainingVO;
import java.time.LocalDate;
import java.util.List;

public interface PrivateTrainingService {
    /** 按身份和筛选条件查询私教预约。 */
    PageResult<PrivateTrainingVO> list(Long memberId, Long coachId, LocalDate startDate, LocalDate endDate,
                                       TrainingStatus status, PageRequest page, LoginUser operator);

    /** 读取工作台周排班，调用方负责校验教练归属。 */
    List<PrivateTrainingVO> coachWeek(long coachId, LocalDate start, LocalDate end);

    /** 核验有效课包和预约时段后生成待确认预约。 */
    PrivateTrainingVO create(PrivateTrainingRequest request, LoginUser operator);

    /** 流转预约状态并通知会员。 */
    PrivateTrainingVO confirm(long id, LoginUser operator);

    PrivateTrainingVO complete(long id, String remark, LoginUser operator);

    PrivateTrainingVO cancel(long id, LoginUser operator);

    /** 记录一次性评价并同步教练均分。 */
    PrivateTrainingVO rate(long id, TrainingRateRequest request, LoginUser operator);
}
