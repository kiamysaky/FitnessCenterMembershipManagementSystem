package com.fitness.service.impl;

import com.fitness.common.BusinessTime;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.mapper.SqliteBackupMapper;
import com.fitness.mapper.SqliteBackupMapper.SchemaObject;
import com.fitness.service.AuditLogService;
import com.fitness.service.DatabaseBackupService;
import com.fitness.vo.DownloadVO;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 导出表、数据、序列及独立索引，保留一次可一致还原的数据库快照。 */
@Service
public class DatabaseBackupServiceImpl implements DatabaseBackupService {
    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final SqliteBackupMapper database;
    private final AuditLogService audit;
    private final BusinessTime time;

    public DatabaseBackupServiceImpl(SqliteBackupMapper database, AuditLogService audit, BusinessTime time) {
        this.database = database;
        this.audit = audit;
        this.time = time;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DownloadVO exportSqlBackup(LoginUser operator) {
        if (operator.getRole() != Role.ADMIN) {
            throw BusinessException.forbidden("仅管理员可导出数据库备份");
        }
        String fileName = "fitness_center_backup_" + OffsetDateTime.parse(time.now()).format(FILE_TIMESTAMP) + ".sql";
        // 先写入审计，使数据库与本次备份包含同一条记录。生成失败时一并回滚。
        audit.record(operator, "SYSTEM", "BACKUP_EXPORT", "导出数据库备份 " + fileName);
        List<SchemaObject> schema = database.schema();
        List<SchemaObject> tables = schema.stream().filter(entry -> "table".equals(entry.getType())).toList();
        StringBuilder sql = new StringBuilder("PRAGMA foreign_keys = OFF;\nBEGIN TRANSACTION;\n");
        for (SchemaObject table : tables.reversed()) {
            sql.append("DROP TABLE IF EXISTS ").append(database.identifier(table.getName())).append(";\n");
        }
        for (SchemaObject table : tables) {
            sql.append(table.getSql()).append(";\n");
            database.visitInserts(table.getName(), insert -> sql.append(insert).append('\n'));
        }
        if (database.hasSequence()) {
            sql.append("DELETE FROM sqlite_sequence;\n");
            database.visitInserts("sqlite_sequence", insert -> sql.append(insert).append('\n'));
        }
        schema.stream().filter(entry -> !"table".equals(entry.getType()))
                .forEach(entry -> sql.append(entry.getSql()).append(";\n"));
        sql.append("COMMIT;\nPRAGMA foreign_keys = ON;\n");
        return new DownloadVO(fileName, sql.toString().getBytes(StandardCharsets.UTF_8));
    }
}
