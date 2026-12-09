package com.fitness.mapper;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

/** 读取 SQLite 自身的 DDL，并使用 SQLite 的字面量规则序列化每列。 */
@Repository
public class SqliteBackupMapper {
    private final JdbcTemplate jdbc;

    public SqliteBackupMapper(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<SchemaObject> schema() {
        return jdbc.query("""
                SELECT type, name, sql FROM sqlite_schema
                WHERE substr(name, 1, 7) <> 'sqlite_' AND sql IS NOT NULL
                ORDER BY rowid
                """, (rs, row) -> new SchemaObject(rs.getString("type"), rs.getString("name"), rs.getString("sql")));
    }

    public boolean hasSequence() {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM sqlite_schema WHERE name = 'sqlite_sequence')", Boolean.class));
    }

    /** 数据和标识符均取自 SQLite 元数据，跳过不能显式写入的生成列。 */
    public void visitInserts(String table, Consumer<String> insert) {
        String tableName = identifier(table);
        List<String> columns = jdbc.queryForList("SELECT name FROM pragma_table_xinfo(?) WHERE hidden = 0 ORDER BY cid",
                String.class, table).stream().map(this::identifier).toList();
        String values = columns.stream().map(this::literal).collect(Collectors.joining(" || ',' || "));
        String prefix = "INSERT INTO " + tableName + " (" + String.join(",", columns) + ") VALUES(";
        jdbc.query("SELECT " + values + " FROM " + tableName,
                (RowCallbackHandler) rs -> insert.accept(prefix + rs.getString(1) + ");"));
    }

    public String identifier(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String literal(String column) {
        // SQLite 的 quote() 会截断含 NUL 的 TEXT，按原字节生成其可还原形式。
        return "CASE WHEN typeof(" + column + ") = 'text' AND instr(" + column + ", char(0)) > 0"
                + " THEN 'CAST(X''' || hex(CAST(" + column + " AS BLOB)) || ''' AS TEXT)'"
                + " ELSE quote(" + column + ") END";
    }

    public static final class SchemaObject {
        private final String type;
        private final String name;
        private final String sql;

        public SchemaObject(String type, String name, String sql) {
            this.type = type;
            this.name = name;
            this.sql = sql;
        }

        public String getType() {
            return type;
        }

        public String getName() {
            return name;
        }

        public String getSql() {
            return sql;
        }
    }
}
