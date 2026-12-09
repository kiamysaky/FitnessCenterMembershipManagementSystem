package com.fitness.service.impl;

import com.fitness.common.BusinessTime;
import com.fitness.config.security.LoginUser;
import com.fitness.entity.AuditLog;
import com.fitness.mapper.AuditLogMapper;
import com.fitness.service.AuditLogService;
import org.springframework.stereotype.Service;

/** 持久化关键业务操作的审计流水。 */
@Service
public class AuditLogServiceImpl implements AuditLogService {
    private final AuditLogMapper auditLogMapper;
    private final BusinessTime time;

    public AuditLogServiceImpl(AuditLogMapper auditLogMapper, BusinessTime time) {
        this.auditLogMapper = auditLogMapper;
        this.time = time;
    }

    @Override
    public void record(LoginUser operator, String module, String action, String detail) {
        AuditLog log = new AuditLog();
        log.setOperatorId(operator.getUserId());
        log.setOperatorName(operator.getRealName());
        log.setModule(module);
        log.setAction(action);
        log.setDetail(detail);
        log.setCreatedAt(time.now());
        auditLogMapper.insert(log);
    }
}
