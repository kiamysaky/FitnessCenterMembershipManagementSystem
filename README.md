# 健身中心会员管理系统（Fitness Center Membership Management System）

前后端分离架构的健身中心会员管理系统，面向 **管理员/前台、教练、会员** 三类角色，覆盖会员档案与体测记录、会员卡套餐与办卡续费、团课与私教预约、前台入场签到与消费财务流水、场馆公告反馈及经营数据看板等核心业务。

## 技术栈

- **后端**：Java（JDK 17+）+ Spring Boot 3.x + Maven（`mvnw`）+ MyBatis-Plus + JWT / BCrypt + SpringDoc OpenAPI 3
- **前端**：Vue 3 + TypeScript + Vite + Element Plus + Pinia + Vue Router + Axios + ECharts
- **数据库**：SQLite 3（内置标准 `.sql` 建表、演示数据与备份导出）
- **测试**：JUnit 5 + Spring Boot Test + MockMvc

## 仓库目录结构

```text
.
├── backend/                  # Spring Boot 3 (Java) 后端工程
├── frontend/                 # Vue 3 + TypeScript 前端工程
├── database/                 # SQLite 建表脚本、演示数据与备份脚本
└── docs/                     # 课程设计项目文档
```

## 快速导航

- 项目文档总览：[docs/README.md](./docs/README.md)
- 数据库脚本说明：[database/README.md](./database/README.md)
