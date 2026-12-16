# 健身中心会员管理系统（Fitness Center Membership Management System）

> **最新版本：`v1.3.0`** ｜ 前后端分离全栈架构 ｜ **PC 管理后台 + 会员端移动 H5 + 教练端移动 H5** 全三端 **Google Material Design 3 Expressive** 视觉统一

一套面向健身中心数字化运营的完整会员管理系统，基于 **Java (Spring Boot 3) + Vue 3 (TypeScript + Element Plus + ECharts) + SQLite 3** 构建，实现从会员建档办卡、入场签到、门店设备占用、团课候补与一键消课、私教 1 对 1 预约评价、体测追踪到财务收银退款、经营可视化看板与一键 `.sql` 数据库备份的全业务闭环。

---

## 核心特性

### 1. 全三端协同架构
| 客户端 | 适用角色 | 核心能力 | 访问入口 |
| :--- | :--- | :--- | :--- |
| **PC 管理后台** | 场馆管理员 (`ADMIN`) / 前台接待 (`STAFF`) | ECharts 经营看板、会员档案与体测曲线、6 类卡种与办卡/续费/冻结顺延/挂失补卡/预警、团课防冲突排课与候补核销、教练与私教订单、**门店与设备占用管理**、前台签到收银与原路退款、公告反馈、CSV 导出、审计日志与**一键 18 表 `.sql` 备份** | `http://localhost:5173` |
| **会员端移动 H5** | 健身会员 (`MEMBER`) | 单文件独立运行、密码/演示验证码登录、**自助入场签到签退**、会员卡与套餐明细及预警、团课预约/满员候补/取消、私教预约与星级评价、门店与设备实时占用查看、个人体测趋势与消费账单 | `frontend/mobile/member-h5.html` |
| **教练端移动 H5** | 健身教练 (`COACH`) | 单文件独立运行、今日教学统计概览、**排课一键消课**与出勤核销、1 对 1 私教确认/完成核销并记录训练备注、名下学员详情与体测录入、个人档案管理 | `frontend/mobile/coach-h5.html` |

### 2. Google Material Design 3 Expressive 设计体系（全三端统一）
- **Material You 动态主题**：内置多套精选色相与 `0–359°` 自定义色相实时换肤，支持浅色 / 深色双模式持久化切换，采用 5 层 Tonal Surface 容器层级。
- **圆角多边形与弹簧物理动效**：内置 36 种 `MaterialShapes` 圆角多边形数学引擎与实时二阶阻尼弹簧驱动器，支持多边形按钮形变、连接式按钮组、多边形循环加载器与流动波浪进度条。
- **动态响应可视化**：ECharts 经营看板与体测趋势图表随主题色相与深浅模式实时联动重绘。

---

## 核心业务关联全景

```mermaid
flowchart LR
    User["账号与角色\nsys_user"] --> Member["会员档案\nmember_profile\n(等级/积分/状态)"]
    User --> Coach["教练档案\ncoach_profile\n(专长/均分)"]

    Plan["6类卡种套餐\ncard_plan"] --> Card["会员持卡\nmember_card\n(余期/余次/余额)"]
    Member --> Card

    Card -- "开卡/续费/消费/退款" --> Fin["财务流水\nfinance_transaction"]
    Fin -- "1元=1积分/等级跃迁" --> Member

    Card -- "校验有效/扣次卡" --> Checkin["入场签到签退\ncheckin_record"]
    Store["门店与设备\ngym_store / gym_equipment"] -. "在场容量与器材状态" .-> Checkin

    Course["团课库 & 排期\ncourse / course_schedule"] --> CBooking["团课预约/候补/消课\ncourse_booking"]
    Coach --> Course
    Member --> CBooking
    Card -. "有效卡校验" .-> CBooking

    Card -- "绑定私教包/核销课时" --> PT["1对1私教预约与评价\nprivate_training_booking"]
    Coach --> PT
    Member --> PT
    PT -- "重算星级均分" --> Coach

    Coach -. "跟进录入" .-> Metric["体测档案与BMI趋势\nbody_metric_record"]
    Member --> Metric

    Fin & Checkin & CBooking & Member --> Dash["ECharts看板 / CSV / 审计 / 18表SQL备份"]
```

---

## 技术栈与工程指标

- **后端**：Java（JDK 17+ / 目标字节码 21）+ Spring Boot 3.4.5 + Maven Wrapper（`mvnw`）+ MyBatis-Plus 3.5 + JWT / BCrypt / RBAC + SpringDoc OpenAPI 3（210 个主源码文件）
- **前端**：Vue 3 + TypeScript + Vite 7 + Element Plus + Pinia + Vue Router + Axios + ECharts + 零依赖单文件移动端 H5
- **数据库**：SQLite 3（WAL 模式 + 外键约束，**18 张核心业务表**，内置标准 `.sql` 建表、演示数据与管理员一键备份导出）
- **自动化测试**：JUnit 5 + Spring Boot Test + MockMvc（**79 项核心与全业务集成测试 100% 通过**，覆盖越权拦截、冻结/过期卡入场拦截、满员候补递补、原路退款、门店设备、H5 接口及 `.sql` 备份空白库无损回放）

---

## 快速开始

### 方式一：下载开箱即用 Release 包（推荐，免 Maven / 免 `npm install`）
1. 前往仓库 **Releases** 页面下载最新压缩包 `FitnessCenterMembershipManagementSystem-v1.3.0.zip`（需本机具备 JDK 17+ 与 Node.js 18+）。
2. 解压后运行一键启动脚本：
   - **Windows**：双击或运行 `start-windows.bat`
   - **macOS / Linux**：`chmod +x start-unix.sh && ./start-unix.sh`
3. 访问三端入口：
   - **PC 管理后台**：http://localhost:5173
   - **会员端移动 H5**：http://localhost:5173/mobile/member-h5.html
   - **教练端移动 H5**：http://localhost:5173/mobile/coach-h5.html

### 方式二：源码本地开发启动
1. **启动后端（端口 `8080`）**（首次运行自动建表并装载演示数据）：
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
   - Swagger 接口文档：http://localhost:8080/swagger-ui/index.html
   - 健康检查：http://localhost:8080/actuator/health
2. **启动 PC 管理后台前端（端口 `5173`）**：
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```
3. **打开移动端 H5**：直接用浏览器打开 `frontend/mobile/member-h5.html`（会员端）或 `frontend/mobile/coach-h5.html`（教练端），默认连接 `http://localhost:8080/api/v1`。

### 默认演示账号（密码均为 `123456`）
| 端 / 角色 | 账号 | 密码 | 说明 |
| :--- | :---: | :---: | :--- |
| **PC 管理后台 · 管理员** | `admin` | `123456` | 全权限、退款审批、账号启停、审计日志、一键 SQL 备份 |
| **PC 管理后台 · 前台** | `staff` | `123456` | 会员建档、办卡卡务、排课核销、签到收银、门店设备维护 |
| **教练端 H5 · 健身教练** | `coach1` / `coach2` | `123456` | 今日统计、排课一键消课、私教确认核销、学员体测录入 |
| **会员端 H5 · 健身会员** | `member1` / `member2` / `member3` | `123456` | 支持密码或演示验证码登录、自助签到、约课候补、评价与账单 |

---

## 仓库目录结构

```text
.
├── backend/                     # Spring Boot 3 (Java) 后端工程（210 个源文件 + 79 项集成测试）
├── frontend/                    # Vue 3 + TypeScript PC 管理后台（M3 Expressive）
│   └── mobile/                  # 单文件移动端 H5（member-h5.html / coach-h5.html）
├── database/                    # 18 表 SQLite 建表脚本、演示数据与最终备份脚本
└── docs/                        # 《软件工程》全套 9 份课程设计文档
```

## 版本演进

- **`v1.3.0`**：会员端与教练端单文件移动 H5 全面升级 Material Design 3 Expressive 视觉与动态主题体系，实现全三端风格统一。
- **`v1.2.0`**：新增会员端 & 教练端单文件移动 H5、门店与设备占用管理（18 张表）、会员自助签到签退、教练端一键消课及 PC 管理后台角色收口与登出审计。
- **`v1.1.0`**：基于 Material Design 3 Expressive 规范全面重写 PC 前端（Material You 动态换肤、浅/深色双模式、36 种圆角多边形弹簧交互与响应式 ECharts）。
- **`v1.0.0`**：完成全栈初版系统交付与《软件工程》全套 9 份课程设计文档。

## 文档导航

- 课程设计文档总览：[docs/README.md](./docs/README.md)
- 系统配置与安装说明：[docs/08-deployment-guide.md](./docs/08-deployment-guide.md)
- 数据库脚本与备份说明：[database/README.md](./database/README.md)
