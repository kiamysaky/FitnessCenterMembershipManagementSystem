package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.PageRequest;
import com.fitness.entity.AuditLog;
import com.fitness.entity.SysUser;
import com.fitness.mapper.AuditLogMapper;
import com.fitness.mapper.SysUserMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.SystemAdminService;
import com.fitness.vo.AccountVO;
import com.fitness.vo.AuditLogVO;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 管理审计日志和系统账号可用性。 */
@Service
public class SystemAdminServiceImpl implements SystemAdminService {
    private final SysUserMapper users;
    private final AuditLogMapper logs;
    private final AuditLogService audit;
    private final BusinessTime time;

    public SystemAdminServiceImpl(SysUserMapper users, AuditLogMapper logs, AuditLogService audit, BusinessTime time) {
        this.users = users;
        this.logs = logs;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public PageResult<AuditLogVO> auditLogs(Long operatorId, String module, String action,
                                           LocalDate startDate, LocalDate endDate, PageRequest page) {
        BookingAgenda.requireDateRange(startDate, endDate);
        return PageQueries.fetch(logs, Wrappers.<AuditLog>lambdaQuery()
                .eq(operatorId != null, AuditLog::getOperatorId, operatorId)
                .eq(module != null, AuditLog::getModule, module)
                .eq(action != null, AuditLog::getAction, action)
                .ge(startDate != null, AuditLog::getCreatedAt, startDate)
                .lt(endDate != null, AuditLog::getCreatedAt, endDate == null ? null : endDate.plusDays(1))
                .orderByDesc(AuditLog::getCreatedAt, AuditLog::getId), page,
                row -> new AuditLogVO(row.getId(), row.getOperatorId(), row.getOperatorName(),
                        row.getModule(), row.getAction(), row.getDetail(), row.getCreatedAt()));
    }

    @Override
    public PageResult<AccountVO> users(String keyword, Role role, AccountStatus status, PageRequest page) {
        return PageQueries.fetch(users, Wrappers.<SysUser>lambdaQuery()
                .and(keyword != null && !keyword.isBlank(), q -> q.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getRealName, keyword).or().like(SysUser::getPhone, keyword))
                .eq(role != null, SysUser::getRole, role).eq(status != null, SysUser::getStatus, status)
                .orderByAsc(SysUser::getId), page, this::toView);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AccountVO changeUserStatus(long id, AccountStatus status, LoginUser operator) {
        SysUser user = users.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("账号不存在");
        }
        if (id == operator.getUserId() && status == AccountStatus.DISABLED) {
            throw new BusinessException("不能停用当前登录的管理员账号");
        }
        if (user.getStatus() != status) {
            user.setStatus(status);
            user.setUpdatedAt(time.now());
            users.updateById(user);
            audit.record(operator, "SYSTEM", "USER_STATUS", "账号 " + user.getUsername() + " 状态切换为 " + status);
        }
        return toView(user);
    }

    private AccountVO toView(SysUser user) {
        return new AccountVO(user.getId(), user.getUsername(), user.getRealName(), user.getPhone(), user.getRole(),
                user.getStatus(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
