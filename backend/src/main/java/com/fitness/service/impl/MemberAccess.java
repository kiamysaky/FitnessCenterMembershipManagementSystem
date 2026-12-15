package com.fitness.service.impl;

import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.mapper.MemberProfileMapper;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** 在业务层按会员归属或教练学员关系限制数据访问。 */
@Component
public class MemberAccess {
    private final MemberProfileMapper members;

    public MemberAccess(MemberProfileMapper members) {
        this.members = members;
    }

    /** 工作台学员档案允许读取未取消的预约关系，不扩大体测读写权限。 */
    void requireStudent(long memberId, long coachId) {
        if (!members.isWorkbenchStudent(memberId, coachId)) {
            throw BusinessException.forbidden("无权访问该会员的数据");
        }
    }

    public void requireVisible(long memberId, LoginUser user) {
        boolean allowed = switch (user.getRole()) {
            case ADMIN, STAFF -> true;
            case MEMBER -> Objects.equals(user.getMemberId(), memberId);
            case COACH -> members.isAssignedToCoach(memberId, requireCoachId(user));
        };
        if (!allowed) {
            throw BusinessException.forbidden("无权访问该会员的数据");
        }
    }

    public Long scopeMember(Long requestedMemberId, LoginUser user) {
        if (requestedMemberId != null) {
            requireVisible(requestedMemberId, user);
        }
        if (user.getRole() != Role.MEMBER) {
            return requestedMemberId;
        }
        if (user.getMemberId() == null) {
            throw BusinessException.forbidden("当前账号没有会员档案");
        }
        return user.getMemberId();
    }

    public long requireCoachId(LoginUser user) {
        if (user.getCoachId() == null) {
            throw BusinessException.forbidden("当前账号没有教练档案");
        }
        return user.getCoachId();
    }
}
