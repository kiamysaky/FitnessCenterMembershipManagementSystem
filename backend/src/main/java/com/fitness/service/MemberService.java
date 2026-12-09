package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.common.enums.MemberStatus;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.BodyMetricRequest;
import com.fitness.dto.CreateMemberRequest;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.dto.UpdateMemberRequest;
import com.fitness.vo.BodyMetricVO;
import com.fitness.vo.MemberVO;
import java.util.List;

public interface MemberService {
    /** 自助注册时同步生成会员账号和档案。 */
    MemberVO register(RegisterRequest request);

    /** 前台或管理员新建会员档案。 */
    MemberVO create(CreateMemberRequest request, LoginUser operator);

    /** 按分页条件与当前用户的数据范围检索档案。 */
    PageResult<MemberVO> search(MemberSearchRequest request, LoginUser operator);

    /** 读取允许访问的会员档案。 */
    MemberVO get(long memberId, LoginUser operator);

    /** 编辑会员资料并按积分重算等级。 */
    MemberVO update(long memberId, UpdateMemberRequest request, LoginUser operator);

    /** 校验并变更会员的生命周期状态。 */
    MemberVO changeStatus(long memberId, MemberStatus status, LoginUser operator);

    /** 按测量日期返回体测历史，用于展示趋势。 */
    List<BodyMetricVO> listMetrics(long memberId, LoginUser operator);

    /** 校验教练归属、计算 BMI 并录入新体测。 */
    BodyMetricVO addMetric(long memberId, BodyMetricRequest request, LoginUser operator);
}
