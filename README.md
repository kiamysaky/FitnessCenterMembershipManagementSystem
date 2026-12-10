# 健身中心会员管理系统（Fitness Center Membership Management System）

前后端分离架构的健身中心会员管理系统（v1.0.0），面向 **管理员/前台、教练、会员** 三类角色，完整覆盖会员档案与体测趋势、6 类会员卡套餐与办卡续费/冻结/挂失预警、团课防冲突排课与预约候补、1 对 1 私教预约与星级评价、教练工作台、前台入场签到与消费退款流水、公告提醒与反馈、ECharts 经营数据看板、CSV 报表导出及一键标准 `.sql` 数据库备份。

## 技术栈

- **后端**：Java（JDK 17+，实测兼容 JDK 26）+ Spring Boot 3.4.5 + Maven Wrapper（`mvnw`）+ MyBatis-Plus 3.5 + JWT / BCrypt + SpringDoc OpenAPI 3
- **前端**：Vue 3 + TypeScript + Vite 7 + Element Plus + Pinia + Vue Router + Axios + ECharts
- **数据库**：SQLite 3（零配置本地持久化，内置标准 `.sql` 建表、演示数据与一键备份导出）
- **自动化测试**：JUnit 5 + Spring Boot Test + MockMvc（44 项核心与全业务集成测试 100% 通过）

## 快速启动

### 1. 启动后端（端口 `8080`）
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
启动后自动建表并装载演示数据；Swagger 接口文档：http://localhost:8080/swagger-ui/index.html

### 2. 启动前端（端口 `5173`）
```powershell
cd frontend
npm install
npm run dev
```
浏览器访问：http://localhost:5173

### 3. 默认演示账号（密码均为 `123456`，登录页支持一键填充）
- 管理员：`admin`
- 前台接待：`staff`
- 健身教练：`coach1`、`coach2`
- 健身会员：`member1`、`member2`、`member3`

## 仓库目录结构

```text
.
├── backend/                  # Spring Boot 3 (Java) 后端工程（190 个源文件 + 44 项集成测试）
├── frontend/                 # Vue 3 + TypeScript + Element Plus + ECharts 前端工程
├── database/                 # SQLite 建表脚本、演示数据与最终备份 (backup/fitness_center_backup.sql)
└── docs/                     # 《软件工程》全套 9 份课程设计文档
```

## 文档导航

- 课程设计文档总览：[docs/README.md](./docs/README.md)
- 系统配置与安装说明：[docs/08-deployment-guide.md](./docs/08-deployment-guide.md)
- 数据库脚本与备份说明：[database/README.md](./database/README.md)
