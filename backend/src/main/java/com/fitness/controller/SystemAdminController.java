package com.fitness.controller;

import com.fitness.common.api.PageResult;
import com.fitness.common.api.Result;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.config.security.RequireRoles;
import com.fitness.dto.AccountStatusRequest;
import com.fitness.dto.PageRequest;
import com.fitness.service.DatabaseBackupService;
import com.fitness.service.SystemAdminService;
import com.fitness.vo.AccountVO;
import com.fitness.vo.AuditLogVO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 系统用户、审计日志与数据库备份。 */
@RestController
@RequestMapping("/api/v1/system")
@SecurityRequirement(name = "bearerAuth")
@RequireRoles(Role.ADMIN)
public class SystemAdminController {
    private final SystemAdminService service;
    private final DatabaseBackupService backup;

    public SystemAdminController(SystemAdminService service, DatabaseBackupService backup) {
        this.service = service;
        this.backup = backup;
    }

    /** 按操作人、模块、动作和日期范围查询审计日志。 */
    @GetMapping("/audit-logs")
    public Result<PageResult<AuditLogVO>> auditLogs(@RequestParam(required = false) @Positive Long operatorId,
            @RequestParam(required = false) String module, @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Valid @ModelAttribute PageRequest page) {
        return Result.ok(service.auditLogs(operatorId, module, action, startDate, endDate, page));
    }

    /** 按关键词、角色及启停状态检索系统账号。 */
    @GetMapping("/users")
    public Result<PageResult<AccountVO>> users(@RequestParam(required = false) String keyword,
            @RequestParam(required = false) Role role, @RequestParam(required = false) AccountStatus status,
            @Valid @ModelAttribute PageRequest page) {
        return Result.ok(service.users(keyword, role, status, page));
    }

    /** 根据请求中的用户编号更新账号启停状态。 */
    @PatchMapping("/users")
    public Result<AccountVO> updateUser(@Valid @RequestBody AccountStatusRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        if (request.getUserId() == null) {
            throw new BusinessException("账号编号不能为空");
        }
        return Result.ok(service.changeUserStatus(request.getUserId(), request.getStatus(), operator));
    }

    /** 更新指定账号的启停状态。 */
    @PatchMapping("/users/{id}")
    public Result<AccountVO> updateUserById(@PathVariable @Positive long id,
            @Valid @RequestBody AccountStatusRequest request,
            @RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        if (request.getUserId() != null && request.getUserId() != id) {
            throw new BusinessException("请求中的账号编号不一致");
        }
        return Result.ok(service.changeUserStatus(id, request.getStatus(), operator));
    }

    /** 下载可还原的 SQLite SQL 备份。 */
    @GetMapping("/backup/sql")
    public ResponseEntity<byte[]> backup(@RequestAttribute(LoginUser.ATTRIBUTE) LoginUser operator) {
        return Attachments.download(backup.exportSqlBackup(operator), MediaType.APPLICATION_OCTET_STREAM);
    }
}
