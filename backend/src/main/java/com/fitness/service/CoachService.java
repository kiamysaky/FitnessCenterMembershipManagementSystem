package com.fitness.service;

import com.fitness.common.enums.CoachStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CoachRequest;
import com.fitness.vo.CoachProfileVO;
import com.fitness.vo.CoachStudentDetailVO;
import com.fitness.vo.CoachStudentSummaryVO;
import com.fitness.vo.CoachTodayOverviewVO;
import com.fitness.vo.CoachVO;
import com.fitness.vo.CoachWorkbenchVO;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface CoachService {
    /** 查询教练档案。 */
    List<CoachVO> list(CoachStatus status, LoginUser operator);

    /** 从已有教练账号建档，或在同一事务内新建账号和档案。 */
    CoachVO create(CoachRequest request, LoginUser operator);

    /** 编辑档案及在职状态。 */
    CoachVO update(long id, CoachRequest request, LoginUser operator);

    /** 汇总当日排课与跨日期的待办提醒。 */
    CoachTodayOverviewVO today(Long coachId, LoginUser operator);

    /** 查询工作台所属教练的个人资料。 */
    CoachProfileVO profile(Long coachId, LoginUser operator);

    /** 列出名下学员、主卡及剩余课时。 */
    List<CoachStudentSummaryVO> students(Long coachId, LoginUser operator);

    /** 查询名下学员持卡和该教练的授课记录。 */
    CoachStudentDetailVO studentDetail(Long coachId, long memberId, LoginUser operator);

    /** 查询工作周排班、名下学员和指定月份授课业绩。 */
    CoachWorkbenchVO summary(Long coachId, LocalDate weekStart, YearMonth month, LoginUser operator);
}
