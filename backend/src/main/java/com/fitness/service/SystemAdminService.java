package com.fitness.service;

import com.fitness.common.api.PageResult;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Role;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.PageRequest;
import com.fitness.vo.AccountVO;
import com.fitness.vo.AuditLogVO;
import java.time.LocalDate;

public interface SystemAdminService {
    /** 按操作人、业务模块和时间查询审计日志。 */
    PageResult<AuditLogVO> auditLogs(Long operatorId, String module, String action, LocalDate startDate,
                                    LocalDate endDate, PageRequest page);

    /** 检索账号并管理启停状态。 */
    PageResult<AccountVO> users(String keyword, Role role, AccountStatus status, PageRequest page);

    AccountVO changeUserStatus(long id, AccountStatus status, LoginUser operator);
}
