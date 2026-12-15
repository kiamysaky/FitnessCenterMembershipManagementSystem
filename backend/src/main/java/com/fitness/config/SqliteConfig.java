package com.fitness.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 配置每个 SQLite 连接，并在一个事务中建表和按需补充演示数据。 */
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
            runScript(dataSource, new ClassPathResource("db/schema.sql"));
            if (seedEnabled) {
                seedEmptyTables(dataSource, jdbc);
            }
        });
    }

    /** 同一份可独立执行的脚本分段初始化，老库仅执行门店段，避免重放原有业务数据。 */
    private void seedEmptyTables(DataSource dataSource, JdbcTemplate jdbc) {
        boolean seedCore = jdbc.queryForObject("SELECT NOT EXISTS(SELECT 1 FROM sys_user)", Boolean.class);
        boolean seedStores = jdbc.queryForObject("SELECT NOT EXISTS(SELECT 1 FROM gym_store)", Boolean.class);
        if (!seedCore && !seedStores) {
            return;
        }
        String script;
        try {
            script = new ClassPathResource("db/seed.sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("读取演示数据失败", e);
        }
        String[] sections = script.split("-- seed:gym_store", 2);
        if (sections.length != 2) {
            throw new IllegalStateException("db/seed.sql 缺少门店数据分段标记");
        }
        if (seedCore) {
            runScript(dataSource, new ByteArrayResource(sections[0].getBytes(StandardCharsets.UTF_8)));
        }
        if (seedStores) {
            runScript(dataSource, new ByteArrayResource(sections[1].getBytes(StandardCharsets.UTF_8)));
        }
    }

    private void runScript(DataSource dataSource, Resource script) {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator(script);
        populator.setSqlScriptEncoding("UTF-8");
        populator.execute(dataSource);
    }
}
