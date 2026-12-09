package com.fitness.vo;

/** 关键操作审计记录。 */
public final class AuditLogVO {
    private final Long id;
    private final Long operatorId;
    private final String operatorName;
    private final String module;
    private final String action;
    private final String detail;
    private final String createdAt;

    public AuditLogVO(Long id, Long operatorId, String operatorName, String module, String action,
            String detail, String createdAt) {
        this.id = id;
        this.operatorId = operatorId;
        this.operatorName = operatorName;
        this.module = module;
        this.action = action;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public String getModule() {
        return module;
    }

    public String getAction() {
        return action;
    }

    public String getDetail() {
        return detail;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
