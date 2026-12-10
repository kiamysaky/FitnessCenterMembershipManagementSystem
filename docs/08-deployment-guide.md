# 08. 系统配置与安装说明

> **项目名称**：健身中心会员管理系统（Fitness Center Membership Management System）  
> **文档编号**：SE-DOC-08  
> **版本**：v1.0  
> **编制阶段**：阶段七（递交阶段）

---

## 1. 运行环境要求

| 组件 | 最低要求 | 实测验证版本 | 说明 |
| :--- | :--- | :--- | :--- |
| 操作系统 | Windows 10/11、macOS 或 Linux | Windows 11 x64 | 跨平台运行 |
| Java JDK | JDK 17+ | JDK 26.0.1 | 仅需安装 JDK，无需单独安装 Maven（后端内置 `mvnw` / `mvnw.cmd`） |
| Node.js | Node.js 18+（推荐 20+） | Node.js v24.20.0 + npm 12.2.0 | 用于运行和构建 Vue 3 前端 |
| 数据库 | 零配置内置 SQLite 3 | `sqlite-jdbc` 3.49.1.0 | 无需安装独立数据库服务，启动自动建表并装载演示数据 |
| 浏览器 | Chrome / Edge / Firefox 现代版本 | — | 访问 `http://localhost:5173` |

---

## 2. 快速安装与一键启动步骤

### 2.1 启动后端服务（端口 `8080`）

打开终端进入 `backend/` 目录，使用内置 Maven Wrapper 直接启动（首次运行会自动下载 Maven 3.9.9 与依赖包）：

**Windows (PowerShell / CMD)**：
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**：
```bash
cd backend
./mvnw spring-boot:run
```

> 也可先打包为可执行 JAR 后运行：
> ```powershell
> cd backend
> .\mvnw.cmd clean package
> java -jar target\fitness-center-1.0.0-SNAPSHOT.jar
> ```

后端启动成功后：
- 数据库文件将自动创建在 `backend/data/fitness_center.db`，并自动执行建表脚本与演示初始数据。
- 健康检查地址：http://localhost:8080/actuator/health
- Swagger API 文档地址：http://localhost:8080/swagger-ui/index.html

### 2.2 启动前端服务（端口 `5173`）

新开一个终端进入 `frontend/` 目录：

```powershell
cd frontend
npm install
npm run dev
```

启动成功后，在浏览器访问：**http://localhost:5173**（Vite 已配置自动将 `/api` 请求代理至 `http://localhost:8080`）。

> 如需前端生产打包：执行 `npm run build`，静态产物输出至 `frontend/dist/`。

---

## 3. 默认演示账号（密码均为 `123456`）

登录页面内置了四类典型角色的一键填充快捷按钮，也可手动输入以下账号：

| 角色 | 登录账号 | 密码 | 姓名 | 可演示的核心功能 |
| :--- | :---: | :---: | :--- | :--- |
| **场馆管理员** | `admin` | `123456` | 张明 | 经营 ECharts 看板、全部业务管理、退款审批、CSV 导出、账号启停、审计日志、**一键导出 `.sql` 数据库备份** |
| **前台接待员** | `staff` | `123456` | 林小雨 | 会员建档、办卡续费/冻结/挂失、入场签到签退、商品/储值消费收银、团课排课核销、公告反馈 |
| **健身教练** | `coach1` | `123456` | 陈浩 | 教练工作台（月度课时与评分）、团课核销、1 对 1 私教确认/完成核销与训练备注、名下学员体测录入 |
| **健身教练** | `coach2` | `123456` | 苏婉 | 瑜伽/普拉提教练视角排班与私教管理 |
| **健身会员** | `member1` | `123456` | 李华 | 我的会员卡与到期预警、团课在线预约/满员候补/取消、私教预约与星级评价、体测趋势图、账单与反馈 |
| **健身会员** | `member2` / `member3` | `123456` | 王芳 / 赵磊 | 辅助演示多会员并发/候补递补与多角色数据隔离 |

---

## 4. 可选环境变量配置

后端配置文件位于 `backend/src/main/resources/application.yml`，支持通过环境变量或命令行参数按需覆盖：

| 环境变量 | 默认值 | 说明 |
| :--- | :--- | :--- |
| `FITNESS_SQLITE_PATH` | `data/fitness_center.db` | SQLite 数据库文件路径 |
| `FITNESS_SEED_ENABLED` | `true` | 空库首次启动时是否自动装载演示数据 |
| `FITNESS_JWT_SECRET` | （留空自动生成随机密钥） | 生产环境建议配置 ≥ 32 字节固定密钥 |
| `FITNESS_JWT_LIFETIME` | `PT8H` | JWT 有效期（ISO-8601 时长格式，默认 8 小时） |
| `FITNESS_CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | 允许跨域访问的前端源列表 |

---

## 5. 数据库备份与恢复操作说明

### 5.1 系统内一键导出备份（推荐）
1. 使用管理员账号 `admin` 登录前端系统。
2. 进入左侧菜单 **“系统治理”**（`/system`），点击 **“一键导出 SQL 备份”** 按钮，浏览器将自动下载包含完整 DDL、全部 16 张表数据与索引的标准 `.sql` 文件。
3. 本项目递交的最终标准数据库备份文件已预置于：`database/backup/fitness_center_backup.sql`。

### 5.2 从备份文件恢复至全新数据库
使用任意 SQLite CLI 或 Python 内置 `sqlite3` 模块即可将备份无损还原：

```powershell
# 方式一：使用 sqlite3 命令行
sqlite3 restored.db ".read database/backup/fitness_center_backup.sql"

# 方式二：使用 Python（无需额外安装 sqlite3 客户端）
python -c "import sqlite3, pathlib; c=sqlite3.connect('restored.db'); c.executescript(pathlib.Path('database/backup/fitness_center_backup.sql').read_text(encoding='utf-8')); c.close(); print('Restore OK')"
```

---

## 6. 常见问题排查

1. **8080 或 5173 端口被占用**：后端可通过 `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"` 更换端口（并同步修改 `frontend/vite.config.ts` 中的代理目标端口）。
2. **首次启动后端下载依赖较慢**：Maven Wrapper 首次拉取 Maven 3.9.9 与依赖包约需 1–2 分钟，下载完成后后续启动仅需数秒。
3. **重置为全新演示数据**：停止后端服务，删除 `backend/data/fitness_center.db`（及同目录 `-wal`/`-shm` 文件），重新启动后端即可自动重建并加载完整演示数据。
