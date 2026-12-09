package com.fitness.service;

import com.fitness.config.security.LoginUser;
import com.fitness.vo.DownloadVO;

public interface DatabaseBackupService {
    /** 返回可直接导入空白 SQLite 的完整 SQL 文件。 */
    DownloadVO exportSqlBackup(LoginUser operator);
}
