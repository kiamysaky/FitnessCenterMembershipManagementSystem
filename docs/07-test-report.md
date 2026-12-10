# 07. 测试结果与测试报告

> **项目名称**：健身中心会员管理系统（Fitness Center Membership Management System）  
> **文档编号**：SE-DOC-07  
> **版本**：v1.0  
> **编制阶段**：阶段七（测试与验收）  
> **测试日期**：2026-12-10

---

## 1. 测试环境与版本信息

| 项目 | 实测环境配置 |
| :--- | :--- |
| 操作系统 | Windows 11 (x64) |
| 后端运行环境 | Oracle JDK 26.0.1（目标字节码 `--release 21`）+ Apache Maven Wrapper 3.9.9 |
| 后端框架版本 | Spring Boot 3.4.5 + MyBatis-Plus 3.5.10.1 + `sqlite-jdbc` 3.49.1.0 + JJWT 0.12.6 |
| 前端运行环境 | Node.js v24.20.0 + npm 12.2.0 + Vite 7.3.8 + TypeScript + Vue 3 + Element Plus + ECharts |
| 被测构建产物 | `backend/target/fitness-center-1.0.0-SNAPSHOT.jar`、`frontend/dist/`（42 文件，1.67 MB） |

---

## 2. 测试执行结果汇总

| 测试类别 | 执行命令 / 方式 | 总用例 / 检查数 | 通过数 | 失败数 | 跳过数 | 通过率 |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| **后端核心集成测试** | `.\mvnw.cmd clean package` (`CoreBackendIntegrationTest`) | 28 | 28 | 0 | 0 | **100%** |
| **后端全业务集成测试** | `.\mvnw.cmd clean package` (`BusinessBackendIntegrationTest`) | 16 | 16 | 0 | 0 | **100%** |
| **前端类型检查与生产构建** | `npm run build` (`vue-tsc --noEmit && vite build`) | 2,356 模块 | 全部通过 | 0 | 0 | **100%** |
| **真实 JAR 端到端 HTTP 冒烟** | 启动打包 JAR + 多角色 API 冒烟脚本 | 10 项核心检查 | 10 | 0 | 0 | **100%** |
| **SQL 备份导出与空白库回放** | `GET /api/v1/system/backup/sql` + Python `sqlite3` 回放 | 16 张表 / 68 行 | 16 / 68 | 0 | 0 | **100%** |

---

## 3. 核心用例与异常边界实测详情

### 3.1 后端自动化集成测试（44 / 44 通过）

执行命令：`cd backend && .\mvnw.cmd clean package`（编译 190 个主源码文件 + 2 个集成测试类，耗时 1 分 20 秒，结果 `BUILD SUCCESS`）。

| 测试类 | 用例数 | 耗时 | 覆盖的关键正向与异常边界场景 |
| :--- | :---: | :---: | :--- |
| `CoreBackendIntegrationTest` | 28 | 16.44 s | 7 演示账号 BCrypt 登录、错误密码拦截、会员注册与手机号查重、未登录 401、角色越权 403、会员水平越权访问他人档案/体测拦截、会员建档检索、体测 BMI 自动计算（保留 1 位小数）、6 类套餐 CRUD（已售套餐删除自动转下架保护历史数据）、办卡/续费/储值充值 + 事务回滚 + 并发办卡、冻结防重与解冻顺延天数、挂失补卡继承余期/余次/余额、7 天到期/低余额/低余次预警 |
| `BusinessBackendIntegrationTest` | 16 | 43.15 s | 团课排期教练与教室时间冲突拦截、会员重复预约拦截、满员禁止直约与允许加入候补、取消预约自动按时间最早顺位递补并写站内通知、团课签到核销与缺席统计、教练档案与工作台月度课时业绩汇总、无私教包预约拦截、私教预约→确认→完成核销扣减 1 课时→一次性星级评价更新教练均分→防重复评价、次卡入场扣次与签退算停留时长、重复入场拦截、冻结/过期卡拒绝入场、储值余额不足拦截、管理员退款原路回冲储值余额与防重复退款、非 ADMIN 退款 403、经营看板聚合 KPI 与 ECharts 序列、UTF-8 BOM CSV 导出、ADMIN 一键 SQL 备份导出并在全新 SQLite 库完整回放比对 |

### 3.2 真实 HTTP 端到端冒烟与 `.sql` 备份恢复实测结果

在独立进程启动 `fitness-center-1.0.0-SNAPSHOT.jar` 后实测结果如下：

1. **健康检查**：`GET /actuator/health` 返回 HTTP 200 `{"status":"UP"}`。
2. **认证与权限拦截**：
   - 未携带 Token 访问 `GET /api/v1/members` → 返回 HTTP `401`。
   - `admin`（`ADMIN`）、`staff`（`STAFF`）、`coach1`（`COACH`）、`member1`（`MEMBER`）使用密码 `123456` 全部登录成功并签发有效 JWT。
   - `member1` 与 `staff` 尝试访问 `GET /api/v1/system/backup/sql` → 均返回 HTTP `403`。
3. **关键业务接口与文件导出**：
   - `GET /api/v1/dashboard/overview` 正常返回 KPI（总会员 3、本月营收 569.5、在场人数 1、预警卡 1）及全部图表序列。
   - `GET /api/v1/coach-workbench/summary`（教练端）与 `GET /api/v1/member-cards`（会员端）均按角色数据隔离正常返回。
   - `GET /api/v1/exports/members.csv` 与 `transactions.csv` 均带标准 UTF-8 BOM（`\xef\xbb\xbf`）。
4. **最终数据库备份导出与空白库无损回放**：
   - 调用 `GET /api/v1/system/backup/sql` 导出最终备份文件 `database/backup/fitness_center_backup.sql`（32,440 字节）。
   - 在全新空白 SQLite 库执行完整回放，实测结果：
     - `PRAGMA integrity_check` → `ok`
     - `PRAGMA foreign_key_check` → 空（0 处外键违例）
     - 16 张业务表全部无损还原（总计 68 行初始记录）：
       - `sys_user` (7)、`member_profile` (3)、`coach_profile` (2)、`body_metric_record` (6)、`card_plan` (6)、`member_card` (6)、`course` (4)、`course_schedule` (4)、`course_booking` (5)、`private_training_booking` (2)、`checkin_record` (3)、`finance_transaction` (10)、`announcement` (3)、`sys_notification` (2)、`feedback_record` (2)、`audit_log` (3)。

### 3.3 前端类型检查与构建测试

- 执行 `cd frontend && npm run build`：`vue-tsc --noEmit` 零类型错误，`vite build` 11.78 秒完成 2,356 模块转换与生产分包（`dist/` 共 42 文件，1.67 MB，零警告零错误）。
- 覆盖访客（`/login`、`/register`）、管理员/前台（11 个核心页面）、管理员系统治理（`/system`）、教练工作台（4 个页面）与会员自助门户（6 个页面），且已在生产包层面完成四角色 DOM 渲染、越权跳转、会话过期与接口联调冒烟验证。

---

## 4. 缺陷跟踪与修复闭环记录

| 缺陷编号 | 发现阶段 | 问题描述 | 修复方案 | 验证状态 |
| :---: | :--- | :--- | :--- | :---: |
| `BUG-001` | 后端核心开发 | 高版本 JDK 26 下第三方注解处理器（Lombok）存在兼容性隐患 | 全后端禁止使用 Lombok，统一采用标准 Java 封装与 Maven `--release 21` 目标编译 | 已闭环 |
| `BUG-002` | 后端业务联调 | 排课冲突与私教预约冲突需同时覆盖团课排期与已有私教时段 | 抽象公共 `BookingAgenda` 冲突检测组件统一校验教练时间交集 | 已闭环 |
| `BUG-003` | 后端测试阶段 | 早期旧构建 JAR 未包含 TASK-002 新增接口导致联调脚本报错 | 执行 `.\mvnw.cmd clean package` 重新全量测试并打包最新可执行 JAR | 已闭环 |

---

## 5. 测试评价与优化建议

1. **总体评价**：系统全部功能需求与非功能需求均已达标，44 项后端自动化集成测试、前端强类型构建及数据库 `.sql` 备份无损回放全部 100% 通过，**满足 v1.0.0 交付与课程设计答辩验收标准**。
2. **后续演进优化建议**（供未来 v1.x 审批迭代参考）：
   - 可在真实桌面浏览器中进一步补充 Playwright E2E 视觉截图测试，对 ECharts 移动端窄屏排版做细粒度调优；
   - 生产部署时建议通过环境变量 `FITNESS_JWT_SECRET` 注入固定高强度密钥，避免服务重启后已签发令牌失效；
   - 后续若场馆规模扩大至高并发多门店，可借助标准 `schema.sql` 平滑迁移至 MySQL 8 / PostgreSQL。
