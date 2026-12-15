package com.fitness.service;

import com.fitness.config.security.LoginUser;
import com.fitness.dto.OpenCardRequest;
import com.fitness.dto.RenewCardRequest;
import com.fitness.vo.CardAlertVO;
import com.fitness.vo.MemberCardVO;
import java.util.List;

public interface MemberCardService {
    /** 在数据权限范围内查询会员持卡。 */
    List<MemberCardVO> list(Long memberId, LoginUser operator);

    /** 按工作台已锁定的教练身份校验学员归属并读取全部持卡。 */
    List<MemberCardVO> listForStudent(long memberId, long coachId);

    /** 办卡并同步记账、积分和审计。 */
    MemberCardVO openCard(OpenCardRequest request, LoginUser operator);

    /** 续期、充值或加次，并同步记账和积分。 */
    MemberCardVO renewCard(long id, RenewCardRequest request, LoginUser operator);

    /** 冻结有效会员卡并记录冻结日期。 */
    MemberCardVO freezeCard(long id, String reason, LoginUser operator);

    /** 解冻并按实际冻结天数顺延到期日。 */
    MemberCardVO unfreezeCard(long id, LoginUser operator);

    /** 停用原卡并补发继承权益的新卡。 */
    MemberCardVO reportLossAndReplace(long id, String reason, LoginUser operator);

    /** 列出到期、低余次或低余额预警。 */
    List<CardAlertVO> listAlerts(Long memberId, LoginUser operator);
}
