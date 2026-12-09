# 04. 概要设计文档（HLD）

> **项目名称**：健身中心会员管理系统（Fitness Center Membership Management System）  
> **文档编号**：SE-DOC-04  
> **版本**：v1.0  
> **编制阶段**：阶段四（概要设计）

---

## 1. 系统总体架构设计

系统采用前后端分离的四层面向对象架构，前端为基于 Vue 3 + TypeScript 的单页应用（SPA），后端为基于 Spring Boot 3 的 RESTful 服务，底层使用零配置 SQLite 3 数据库并支持标准 `.sql` 备份导出。

```mermaid
flowchart TB
    subgraph Client["表现层（Vue 3 + TypeScript + Element Plus + ECharts）"]
        WebAdmin["管理员 / 前台工作台"]
        WebCoach["教练工作台"]
        WebMember["会员自助门户"]
        RouterGuard["Vue Router 角色路由守卫 + Pinia AuthStore + Axios 拦截器"]
        WebAdmin & WebCoach & WebMember --> RouterGuard
    end

    subgraph ApiLayer["接口与安全层（Spring Boot 3 Web + JWT Filter + GlobalExceptionHandler）"]
        JwtFilter["JWT 认证拦截器 / RoleGuard"]
        Controllers["REST Controllers (/api/v1/*) + @Valid DTO 校验 + SpringDoc OpenAPI"]
        JwtFilter --> Controllers
    end

    subgraph BizLayer["业务逻辑层（Service Interface + Impl + @Transactional）"]
        SAuth["认证权限服务"]
        SMember["会员与体测服务"]
        SCard["卡种与办卡续费服务"]
        SCourse["团课排课与预约服务"]
        SPT["教练与私教预约服务"]
        SFin["签到与财务流水服务"]
        SNotice["公告提醒与反馈服务"]
        SAdmin["经营统计 / 审计 / SQL 备份服务"]
    end

    subgraph DataLayer["数据持久层（MyBatis-Plus Mapper + SQLite 3 WAL）"]
        Mappers["BaseMapper + 自定义报表 SQL"]
        SQLite[("SQLite 3 (fitness_center.db)\nPRAGMA foreign_keys=ON, WAL")]
        Backup["标准 .sql 备份导出文件"]
        Mappers --> SQLite
        SQLite --> Backup
    end

    RouterGuard -- "HTTPS/HTTP JSON + Bearer JWT" --> JwtFilter
    Controllers --> SAuth & SMember & SCard & SCourse & SPT & SFin & SNotice & SAdmin
    SAuth & SMember & SCard & SCourse & SPT & SFin & SNotice & SAdmin --> Mappers
```

---

## 2. 功能模块划分结构图

```mermaid
flowchart TD
    Root["健身中心会员管理系统"]
    Root --> M1["M1 认证与权限中心"]
    Root --> M2["M2 会员与体测档案"]
    Root --> M3["M3 会员卡套餐与卡务"]
    Root --> M4["M4 团课与排课预约"]
    Root --> M5["M5 教练与1对1私教"]
    Root --> M6["M6 前台签到与财务流水"]
    Root --> M7["M7 公告提醒与意见反馈"]
    Root --> M8["M8 经营看板与系统治理"]

    M1 --> M1a["登录/注册/JWT/改密/RBAC"]
    M2 --> M2a["会员建档/状态流转/体测与BMI曲线"]
    M3 --> M3a["6类套餐/办卡/续费/冻结解冻/挂失补卡/预警"]
    M4 --> M4a["课程库/防冲突排课/预约候补/签到核销"]
    M5 --> M5a["教练档案/私教预约/课时核销/星级评价/工作台"]
    M6 --> M6a["入场校验/离场签退/储值与商品消费/退款"]
    M7 --> M7a["公告置顶/站内提醒/反馈回复闭环"]
    M8 --> M8a["ECharts看板/CSV导出/审计日志/SQL备份导出"]
```

---

## 3. 数据库概念模型（E-R 图）

系统共设计 **15 张核心关系表**，全部启用外键约束与规范索引，完整覆盖三类角色及九大业务域：

```mermaid
erDiagram
    sys_user ||--o| member_profile : "1对0..1 会员档案"
    sys_user ||--o| coach_profile : "1对0..1 教练档案"
    sys_user ||--o{ sys_notification : "接收站内提醒"
    sys_user ||--o{ audit_log : "产生审计日志"

    member_profile ||--o{ body_metric_record : "记录多次体测"
    member_profile ||--o{ member_card : "持有会员卡"
    member_profile ||--o{ course_booking : "预约团课"
    member_profile ||--o{ private_training_booking : "预约私教"
    member_profile ||--o{ checkin_record : "入场签到签退"
    member_profile ||--o{ finance_transaction : "产生消费/办卡流水"
    member_profile ||--o{ feedback_record : "提交意见反馈"

    card_plan ||--o{ member_card : "套餐实例化"
    coach_profile ||--o{ course_schedule : "执教团课排期"
    coach_profile ||--o{ private_training_booking : "承接1对1私教"
    course ||--o{ course_schedule : "生成周排课"
    course_schedule ||--o{ course_booking : "包含预约/候补"
    member_card ||--o{ checkin_record : "凭卡入场核销"
    member_card ||--o{ private_training_booking : "私教课包核销"
    member_card ||--o{ finance_transaction : "关联办卡/储值流水"
```

### 核心数据表职责总览

| 序号 | 表名 | 中文名称 | 所属模块 |
| :---: | :--- | :--- | :--- |
| 1 | `sys_user` | 系统账号表（含 ADMIN/STAFF/COACH/MEMBER） | M1 认证权限 |
| 2 | `member_profile` | 会员档案表（编号、等级、积分、状态、健康备注） | M2 会员档案 |
| 3 | `body_metric_record` | 会员体测记录表（身高、体重、BMI、体脂率、肌肉量） | M2 体测档案 |
| 4 | `coach_profile` | 教练档案表（专长、资质、评分、简介） | M5 教练私教 |
| 5 | `card_plan` | 会员卡套餐配置表（6类卡种、售价、时长/次数/面额） | M3 卡种套餐 |
| 6 | `member_card` | 会员持卡实例表（卡号、余次、余额、有效期、冻结状态） | M3 办卡续费 |
| 7 | `course` | 团课课程库表（分类、难度、时长、默认容量） | M4 团课管理 |
| 8 | `course_schedule` | 团课排期表（教练、教室、日期时段、容量与已约人数） | M4 团课排课 |
| 9 | `course_booking` | 团课预约与候补表（BOOKED/WAITLISTED/CHECKED_IN/CANCELLED） | M4 团课预约 |
| 10 | `private_training_booking` | 1 对 1 私教预约与评价表（含训练备注与星级评分） | M5 私教预约 |
| 11 | `checkin_record` | 前台入场签到与签退记录表 | M6 前台签到 |
| 12 | `finance_transaction` | 财务收支与消费退款流水表 | M6 消费财务 |
| 13 | `announcement` | 场馆公告表（置顶、状态、发布人） | M7 场馆公告 |
| 14 | `sys_notification` | 站内消息提醒表（续费预警、候补转正、预约状态） | M7 站内提醒 |
| 15 | `feedback_record` | 会员意见反馈与回复表 | M7 意见反馈 |
| 16 | `audit_log` | 关键业务操作审计日志表 | M8 系统治理 |

---

## 4. RESTful API 总览契约

所有接口统一前缀 `/api/v1`，统一返回 `{ code, message, data, timestamp }`。

| 模块 | 方法与路径 | 说明 | 允许角色 |
| :--- | :--- | :--- | :--- |
| **认证中心** | `POST /api/v1/auth/login` | 账号/手机号登录签发 JWT | 公开 |
| | `POST /api/v1/auth/register` | 会员自助注册 | 公开 |
| | `GET /api/v1/auth/me` | 获取当前登录用户信息与档案摘要 | 已登录 |
| | `PUT /api/v1/auth/profile` | 更新个人基础信息 | 已登录 |
| | `PUT /api/v1/auth/password` | 验证旧密码并安全改密 | 已登录 |
| **会员与体测** | `GET / POST /api/v1/members` | 分页检索会员 / 新建会员档案 | `ADMIN, STAFF`（教练可查名下学员） |
| | `GET / PUT /api/v1/members/{id}` | 查看/编辑会员档案 | `ADMIN, STAFF`（会员可查本人） |
| | `PATCH /api/v1/members/{id}/status` | 变更会员状态（正常/冻结/挂失/注销） | `ADMIN, STAFF` |
| | `GET / POST /api/v1/members/{id}/body-metrics` | 查询体测历史及趋势 / 录入新体测 | `ADMIN, STAFF, COACH`（会员查本人） |
| **卡种与卡务** | `GET / POST / PUT / DELETE /api/v1/card-plans` | 卡种套餐查询与维护 | 查询：已登录；写：`ADMIN` |
| | `GET /api/v1/member-cards` | 查询会员卡列表（支持我的卡与全部卡） | 已登录（会员限本人） |
| | `POST /api/v1/member-cards/open` | 为会员开卡办卡并记账 | `ADMIN, STAFF` |
| | `POST /api/v1/member-cards/{id}/renew` | 会员卡续费 / 充值 / 加次 | `ADMIN, STAFF` |
| | `POST /api/v1/member-cards/{id}/freeze` | 冻结会员卡 | `ADMIN, STAFF` |
| | `POST /api/v1/member-cards/{id}/unfreeze` | 解冻会员卡（期限卡自动顺延） | `ADMIN, STAFF` |
| | `POST /api/v1/member-cards/{id}/report-loss` | 挂失并补发新卡 | `ADMIN, STAFF` |
| | `GET /api/v1/member-cards/alerts` | 到期与低余额预警列表 | 已登录（会员限本人） |
| **团课与预约** | `GET / POST / PUT / DELETE /api/v1/courses` | 团课课程库管理 | 查询：已登录；写：`ADMIN, STAFF` |
| | `GET / POST / PUT / DELETE /api/v1/schedules` | 团课排期列表与防冲突排课 | 查询：已登录；写：`ADMIN, STAFF` |
| | `GET /api/v1/course-bookings` | 预约记录查询（按排期或按会员） | 已登录（会员限本人） |
| | `POST /api/v1/course-bookings` | 预约团课（支持满员候补参数 `allowWaitlist`） | `MEMBER, ADMIN, STAFF` |
| | `POST /api/v1/course-bookings/{id}/cancel` | 取消预约并自动递补候补 | `MEMBER(本人), ADMIN, STAFF` |
| | `POST /api/v1/course-bookings/{id}/checkin` | 团课签到核销 / 标记缺席 | `ADMIN, STAFF, COACH` |
| **教练与私教** | `GET / POST / PUT /api/v1/coaches` | 教练档案查询与维护 | 查询：已登录；写：`ADMIN` |
| | `GET /api/v1/coach-workbench/summary` | 教练工作台：个人排班、学员与月度课时业绩 | `COACH, ADMIN` |
| | `GET / POST /api/v1/private-trainings` | 查询/发起 1 对 1 私教预约 | 已登录（按角色隔离） |
| | `POST /api/v1/private-trainings/{id}/confirm` | 教练确认私教预约 | `COACH(本人), ADMIN` |
| | `POST /api/v1/private-trainings/{id}/complete` | 完成授课核销 1 课时并写训练备注 | `COACH(本人), ADMIN` |
| | `POST /api/v1/private-trainings/{id}/cancel` | 取消私教预约 | `MEMBER(本人), COACH(本人), ADMIN` |
| | `POST /api/v1/private-trainings/{id}/rate` | 会员对已完成私教提交星级评价 | `MEMBER(本人)` |
| **签到与财务** | `GET /api/v1/checkins` | 签到记录分页查询与实时在场统计 | `ADMIN, STAFF`（会员查本人） |
| | `POST /api/v1/checkins/in` | 前台会员入场签到（含卡状态校验与次卡核销） | `ADMIN, STAFF` |
| | `POST /api/v1/checkins/{id}/out` | 前台离场签退 | `ADMIN, STAFF` |
| | `GET /api/v1/transactions` | 财务收支流水检索 | `ADMIN, STAFF`（会员查本人） |
| | `POST /api/v1/transactions/consume` | 储值消费 / 商品器材租借收银 | `ADMIN, STAFF` |
| | `POST /api/v1/transactions/{id}/refund` | 退款审批与储值余额原路回冲 | `ADMIN` |
| **公告提醒反馈** | `GET / POST / PUT / DELETE /api/v1/announcements` | 场馆公告发布、置顶与查询 | 查询：已登录；写：`ADMIN, STAFF` |
| | `GET / PATCH /api/v1/notifications` | 站内提醒查询与标记已读 | 已登录（本人） |
| | `GET / POST /api/v1/feedbacks` | 提交意见反馈 / 列表查询 | 已登录（会员限本人） |
| | `POST /api/v1/feedbacks/{id}/reply` | 管理员/前台回复反馈 | `ADMIN, STAFF` |
| **看板与治理** | `GET /api/v1/dashboard/overview` | ECharts 经营看板全量指标与图表数据 | `ADMIN, STAFF` |
| | `GET /api/v1/exports/transactions.csv` | 导出财务流水 CSV（UTF-8 BOM） | `ADMIN, STAFF` |
| | `GET /api/v1/exports/members.csv` | 导出会员台账 CSV（UTF-8 BOM） | `ADMIN, STAFF` |
| | `GET /api/v1/system/audit-logs` | 查询操作审计日志 | `ADMIN` |
| | `GET /api/v1/system/backup/sql` | 一键导出标准 SQLite `.sql` 数据库备份文件 | `ADMIN` |
| | `GET /api/v1/system/users` | 员工与用户账号状态管理 | `ADMIN` |

---

## 5. 运行架构与安全概要设计

- **前后端端口约定**：后端 Spring Boot 默认监听 `8080`，前端 Vite 开发服务器监听 `5173` 并配置 `/api` 代理转发至 `http://localhost:8080`；后端同时配置 CORS 支持本地调试。
- **鉴权流程**：前端登录成功后将 JWT 存入 Pinia + `localStorage`，Axios 请求拦截器自动附带 `Authorization: Bearer <token>`；后端 `JwtAuthenticationFilter` 解析验证签名与有效期后将 `LoginUser(userId, username, role, memberId, coachId)` 放入当前请求上下文，由业务层与权限工具类统一校验。
- **数据初始化**：后端启动时通过 `DatabaseInitializer` 检测 SQLite 文件，自动执行 `PRAGMA foreign_keys = ON; PRAGMA journal_mode = WAL; PRAGMA busy_timeout = 5000;`，幂等执行 `schema.sql` 建表，并在 `sys_user` 为空时自动加载 `seed.sql` 演示数据。
