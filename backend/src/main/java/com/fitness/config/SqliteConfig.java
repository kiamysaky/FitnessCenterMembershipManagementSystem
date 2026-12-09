package com.fitness.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 配置每个 SQLite 连接，并在一个事务中初始化结构和空库演示数据。 */
@Configuration
public class SqliteConfig {
    @Bean
    public DataSource dataSource(@Value("${fitness.sqlite.path}") String location) throws IOException {
        Path file = Path.of(location).toAbsolutePath().normalize();
        Files.createDirectories(file.getParent());
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setBusyTimeout(5000);
        // 写事务先竞争 SQLite 写锁，避免读后写升级失败及并发生成重复卡号。
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }

    @Bean
    public ApplicationRunner databaseInitializer(DataSource dataSource, JdbcTemplate jdbc,
                                                 PlatformTransactionManager transactionManager,
                                                 @Value("${fitness.sqlite.seed-enabled}") boolean seedEnabled) {
        return args -> new TransactionTemplate(transactionManager).executeWithoutResult(transaction -> {
            runScript(dataSource, "db/schema.sql");
            if (seedEnabled && Boolean.TRUE.equals(jdbc.queryForObject(
                    "SELECT NOT EXISTS(SELECT 1 FROM sys_user)", Boolean.class))) {
                runScript(dataSource, "db/seed.sql");
            }
        });
    }

    private void runScript(DataSource dataSource, String path) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(new ClassPathResource(path));
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(dataSource);
    }
}
