package com.fitness.service;

import com.fitness.config.security.LoginUser;

public interface AuditLogService {
    /** 把操作人、业务动作及摘要写入当前事务。 */
    void record(LoginUser operator, String module, String action, String detail);
}
