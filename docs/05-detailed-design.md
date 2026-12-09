# 05. 详细设计文档（DLD）

> **项目名称**：健身中心会员管理系统（Fitness Center Membership Management System）  
> **文档编号**：SE-DOC-05  
> **版本**：v1.0  
> **编制阶段**：阶段五（详细设计）

---

## 1. 核心面向对象类图（Mermaid）

后端遵循严格面向对象分层设计，避免 Lombok 对高版本 JDK 注解处理器的潜在兼容性问题，实体、DTO、VO 均采用标准 Java 封装与强类型枚举：

```mermaid
classDiagram
    class SysUser {
        +Long id
        +String username
        +String passwordHash
        +String role
        +String realName
        +String phone
        +String status
        +String createdAt
    }

    class MemberProfile {
        +Long id
        +Long userId
        +String memberNo
        +String gender
        +String birthDate
        +String emergencyContact
        +String healthNote
        +String levelName
        +Integer points
        +String status
    }

    class MemberCard {
        +Long id
        +String cardNo
        +Long memberId
        +Long planId
        +String cardType
        +String startDate
        +String endDate
        +Integer totalTimes
        +Integer remainingTimes
        +BigDecimal balance
        +String status
        +String frozenAt
    }

    class CourseSchedule {
        +Long id
        +Long courseId
        +Long coachId
        +String roomName
        +String scheduleDate
        +String startTime
        +String endTime
        +Integer maxCapacity
        +Integer bookedCount
        +String status
    }

    class CourseBooking {
        +Long id
        +Long scheduleId
        +Long memberId
        +String status
        +String bookedAt
        +String checkedInAt
    }

    class FinanceTransaction {
        +Long id
        +String txNo
        +Long memberId
        +Long cardId
        +String txType
        +BigDecimal amount
        +String paymentMethod
        +String status
        +Long operatorId
        +String createdAt
    }

    class MemberCardServiceImpl {
        +openCard(OpenCardRequest) MemberCardVO
        +renewCard(Long, RenewCardRequest) MemberCardVO
        +freezeCard(Long, String) MemberCardVO
        +unfreezeCard(Long) MemberCardVO
        +reportLossAndReplace(Long, String) MemberCardVO
        +listAlerts(Long) List~CardAlertVO~
    }

    class CourseBookingServiceImpl {
        +bookCourse(BookCourseRequest) CourseBookingVO
        +cancelBooking(Long) void
        +checkInBooking(Long, String) void
    }

    class CheckinFinanceServiceImpl {
        +checkIn(CheckinRequest) CheckinVO
        +checkOut(Long) CheckinVO
        +consume(ConsumeRequest) TransactionVO
        +refund(Long, String) TransactionVO
    }

    SysUser "1" --> "0..1" MemberProfile
    MemberProfile "1" --> "*" MemberCard
    MemberProfile "1" --> "*" CourseBooking
    CourseSchedule "1" --> "*" CourseBooking
    MemberCard "1" --> "*" FinanceTransaction
    MemberCardServiceImpl ..> MemberCard
    MemberCardServiceImpl ..> FinanceTransaction
    CourseBookingServiceImpl ..> CourseSchedule
    CourseBookingServiceImpl ..> CourseBooking
    CheckinFinanceServiceImpl ..> MemberCard
    CheckinFinanceServiceImpl ..> FinanceTransaction
```

---

## 2. 关键业务时序图（Mermaid）

### 2.1 会员办卡开卡与财务记账时序图

```mermaid
sequenceDiagram
    actor Staff as 前台/管理员
    participant Ctrl as MemberCardController
    participant Svc as MemberCardServiceImpl
    participant DB as SQLite (Transactional)

    Staff->>Ctrl: POST /api/v1/member-cards/open (memberId, planId, paymentMethod)
    Ctrl->>Ctrl: @Valid 参数校验 + 角色权限校验
    Ctrl->>Svc: openCard(request)
    Svc->>DB: 查询 MemberProfile 与 CardPlan
    alt 会员注销/冻结 或 套餐已下架
        Svc-->>Ctrl: 抛出 BusinessException(400)
        Ctrl-->>Staff: 返回清晰中文错误提示
    else 校验通过
        Svc->>Svc: 生成唯一卡号 MC+日期+流水 & 计算到期日/初始次数/余额
        Svc->>DB: INSERT member_card
        Svc->>DB: INSERT finance_transaction (tx_type=OPEN_CARD, status=SUCCESS)
        Svc->>DB: UPDATE member_profile (累加积分并更新等级)
        Svc->>DB: INSERT audit_log
        DB-->>Svc: 提交事务
        Svc-->>Ctrl: 返回 MemberCardVO
        Ctrl-->>Staff: 200 OK { data: MemberCardVO }
    end
```

### 2.2 团课预约、满员候补与取消自动递补时序图

```mermaid
sequenceDiagram
    actor Member as 会员
    participant Ctrl as CourseBookingController
    participant Svc as CourseBookingServiceImpl
    participant DB as SQLite (Transactional)

    Member->>Ctrl: POST /api/v1/course-bookings (scheduleId, allowWaitlist)
    Ctrl->>Svc: bookCourse(request)
    Svc->>DB: 校验会员有效卡、排期未开课、是否已存在有效预约
    alt 已重复预约
        Svc-->>Ctrl: 抛出 BusinessException("您已预约过该场次课程")
    else bookedCount < maxCapacity
        Svc->>DB: INSERT course_booking (status=BOOKED)
        Svc->>DB: UPDATE course_schedule SET booked_count = booked_count + 1
        Svc-->>Member: 返回 BOOKED 预约成功
    else 名额已满且 allowWaitlist=true
        Svc->>DB: INSERT course_booking (status=WAITLISTED)
        Svc-->>Member: 返回 WAITLISTED 已加入候补队列
    else 名额已满且 allowWaitlist=false
        Svc-->>Member: 抛出 BusinessException("课程名额已满")
    end

    Note over Member,DB: 取消预约并触发候补自动递补
    Member->>Ctrl: POST /api/v1/course-bookings/{id}/cancel
    Ctrl->>Svc: cancelBooking(id)
    Svc->>DB: UPDATE course_booking SET status=CANCELLED
    alt 原状态为 BOOKED
        Svc->>DB: 查询最早一条 WAITLISTED 候补记录
        alt 存在候补
            Svc->>DB: 将该候补记录更新为 BOOKED（booked_count 保持不变）
            Svc->>DB: INSERT sys_notification 通知候补会员转正成功
        else 无候补
            Svc->>DB: UPDATE course_schedule SET booked_count = booked_count - 1
        end
    end
    Svc-->>Member: 200 OK 取消成功
```

### 2.3 前台入场签到核销时序图

```mermaid
sequenceDiagram
    actor Staff as 前台接待员
    participant Ctrl as CheckinController
    participant Svc as CheckinServiceImpl
    participant DB as SQLite (Transactional)

    Staff->>Ctrl: POST /api/v1/checkins/in (keyword/memberId, cardId?)
    Ctrl->>Svc: checkIn(request)
    Svc->>DB: 查询会员档案并校验 status == ACTIVE
    Svc->>DB: 检查是否存在未签退的在场记录 (check_out_time IS NULL)
    alt 已在场未签退
        Svc-->>Staff: 抛出 BusinessException("该会员当前已在场馆内，请勿重复签到")
    else 选取并校验有效入场卡
        Svc->>DB: 校验卡片 status == ACTIVE，期限卡未过期 / 次卡 remaining_times > 0
        alt 无可用有效卡或卡已冻结/过期/次卡余次为0
            Svc-->>Staff: 抛出 BusinessException("会员卡不可用：已冻结/已过期或余次不足")
        else 校验通过
            opt 若使用次卡
                Svc->>DB: UPDATE member_card SET remaining_times = remaining_times - 1
            end
            Svc->>DB: INSERT checkin_record (check_in_time=now, status=IN_GYM)
            Svc-->>Staff: 200 OK 签到成功（返回剩余天数/余次与实时在场人数）
        end
    end
```

### 2.4 一键导出标准 SQLite `.sql` 数据库备份时序图

```mermaid
sequenceDiagram
    actor Admin as 管理员
    participant Ctrl as SystemAdminController
    participant Svc as DatabaseBackupServiceImpl
    participant DB as SQLite Connection

    Admin->>Ctrl: GET /api/v1/system/backup/sql
    Ctrl->>Ctrl: 校验角色 == ADMIN
    Ctrl->>Svc: exportSqlBackup()
    Svc->>DB: 查询 sqlite_master 获取全部业务表与索引 DDL
    loop 遍历每张业务表
        Svc->>DB: SELECT * FROM <table>
        Svc->>Svc: 转义单引号/NULL/数值，生成标准 INSERT INTO 语句
    end
    Svc->>DB: 写入 audit_log (BACKUP_EXPORT)
    Svc-->>Ctrl: 返回完整 UTF-8 SQL 脚本字节流
    Ctrl-->>Admin: Content-Disposition: attachment; filename="fitness_center_backup_yyyyMMdd_HHmmss.sql"
```

---

## 3. 完整数据库表结构设计（数据字典）

> 所有表统一采用 `INTEGER PRIMARY KEY AUTOINCREMENT`，开启 `PRAGMA foreign_keys = ON`。

### 3.1 `sys_user`（系统用户表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 用户主键 |
| `username` | `TEXT` | NOT NULL, UNIQUE | 登录账号 |
| `password_hash` | `TEXT` | NOT NULL | BCrypt 密码哈希 |
| `role` | `TEXT` | NOT NULL | `ADMIN` / `STAFF` / `COACH` / `MEMBER` |
| `real_name` | `TEXT` | NOT NULL | 真实姓名 |
| `phone` | `TEXT` | NOT NULL, UNIQUE | 手机号 |
| `email` | `TEXT` | NULL | 邮箱 |
| `avatar` | `TEXT` | NULL | 头像标识 |
| `status` | `TEXT` | NOT NULL DEFAULT `'ACTIVE'` | `ACTIVE` / `DISABLED` |
| `created_at` | `TEXT` | NOT NULL | ISO 创建时间 |
| `updated_at` | `TEXT` | NOT NULL | ISO 更新时间 |

### 3.2 `member_profile`（会员档案表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 会员主键 |
| `user_id` | `INTEGER` | NOT NULL, UNIQUE, FK→`sys_user(id)` | 关联系统账号 |
| `member_no` | `TEXT` | NOT NULL, UNIQUE | 会员编号（如 `M20260001`） |
| `gender` | `TEXT` | NOT NULL DEFAULT `'UNKNOWN'` | `MALE` / `FEMALE` / `UNKNOWN` |
| `birth_date` | `TEXT` | NULL | 出生日期 `YYYY-MM-DD` |
| `emergency_contact` | `TEXT` | NULL | 紧急联系人与电话 |
| `health_note` | `TEXT` | NULL | 健康病史/运动禁忌备注 |
| `level_name` | `TEXT` | NOT NULL DEFAULT `'普通会员'` | 会员等级（普通/银卡/金卡/黑金） |
| `points` | `INTEGER` | NOT NULL DEFAULT 0 | 会员积分 |
| `status` | `TEXT` | NOT NULL DEFAULT `'ACTIVE'` | `ACTIVE` / `FROZEN` / `LOST` / `CANCELLED` |
| `created_at` | `TEXT` | NOT NULL | 创建时间 |
| `updated_at` | `TEXT` | NOT NULL | 更新时间 |

### 3.3 `body_metric_record`（体测记录表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 主键 |
| `member_id` | `INTEGER` | NOT NULL, FK→`member_profile(id)` | 会员 ID |
| `coach_id` | `INTEGER` | NULL, FK→`coach_profile(id)` | 测量教练 ID（可空） |
| `record_date` | `TEXT` | NOT NULL | 测量日期 `YYYY-MM-DD` |
| `height_cm` | `DECIMAL(5,1)` | NOT NULL | 身高（cm） |
| `weight_kg` | `DECIMAL(5,1)` | NOT NULL | 体重（kg） |
| `bmi` | `DECIMAL(4,1)` | NOT NULL | 自动计算 BMI = 体重 / 身高(m)² |
| `body_fat_rate` | `DECIMAL(4,1)` | NULL | 体脂率（%） |
| `muscle_mass_kg` | `DECIMAL(5,1)` | NULL | 肌肉量（kg） |
| `basal_metabolism` | `INTEGER` | NULL | 基础代谢（kcal） |
| `remark` | `TEXT` | NULL | 教练评估与训练建议 |
| `created_at` | `TEXT` | NOT NULL | 创建时间 |

### 3.4 `coach_profile`（教练档案表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 教练主键 |
| `user_id` | `INTEGER` | NOT NULL, UNIQUE, FK→`sys_user(id)` | 关联系统账号 |
| `coach_no` | `TEXT` | NOT NULL, UNIQUE | 教练工号（如 `C2026001`） |
| `specialty` | `TEXT` | NOT NULL | 专长标签（如 `减脂塑形,力量训练`） |
| `certification` | `TEXT` | NULL | 资质证书 |
| `hourly_rate` | `DECIMAL(10,2)` | NOT NULL DEFAULT 200.00 | 私教参考课时费 |
| `bio` | `TEXT` | NULL | 个人简介 |
| `avg_rating` | `DECIMAL(3,2)` | NOT NULL DEFAULT 5.00 | 平均星级评分 |
| `status` | `TEXT` | NOT NULL DEFAULT `'ACTIVE'` | `ACTIVE` / `INACTIVE` |
| `created_at` | `TEXT` | NOT NULL | 创建时间 |
| `updated_at` | `TEXT` | NOT NULL | 更新时间 |

### 3.5 `card_plan`（会员卡套餐表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 套餐主键 |
| `plan_code` | `TEXT` | NOT NULL, UNIQUE | 套餐编码 |
| `plan_name` | `TEXT` | NOT NULL | 套餐名称 |
| `card_type` | `TEXT` | NOT NULL | `TIMES` / `MONTHLY` / `QUARTERLY` / `YEARLY` / `STORED_VALUE` / `PRIVATE_PACKAGE` |
| `price` | `DECIMAL(10,2)` | NOT NULL | 售价（元） |
| `duration_days` | `INTEGER` | NOT NULL DEFAULT 0 | 有效天数（期限卡/课包有效天数） |
| `total_times` | `INTEGER` | NOT NULL DEFAULT 0 | 包含次数/私教课时数 |
| `initial_balance` | `DECIMAL(10,2)` | NOT NULL DEFAULT 0.00 | 储值卡初始到账金额（可含赠金） |
| `description` | `TEXT` | NULL | 权益说明 |
| `status` | `TEXT` | NOT NULL DEFAULT `'ON_SALE'` | `ON_SALE` / `OFF_SALE` |
| `created_at` | `TEXT` | NOT NULL | 创建时间 |
| `updated_at` | `TEXT` | NOT NULL | 更新时间 |

### 3.6 `member_card`（会员持卡表）
| 字段名 | 类型 | 约束 | 说明 |
| :--- | :--- | :--- | :--- |
| `id` | `INTEGER` | PK, AI | 持卡主键 |
| `card_no` | `TEXT` | NOT NULL, UNIQUE | 唯一卡号（如 `MC202612090001`） |
| `member_id` | `INTEGER` | NOT NULL, FK→`member_profile(id)` | 所属会员 |
| `plan_id` | `INTEGER` | NOT NULL, FK→`card_plan(id)` | 关联套餐 |
| `card_type` | `TEXT` | NOT NULL | 冗余卡型便于快速校验 |
| `start_date` | `TEXT` | NOT NULL | 生效日期 `YYYY-MM-DD` |
| `end_date` | `TEXT` | NULL | 到期日期 `YYYY-MM-DD`（储值卡可为空或长期） |
| `total_times` | `INTEGER` | NOT NULL DEFAULT 0 | 累计总次数/总课时 |
| `remaining_times` | `INTEGER` | NOT NULL DEFAULT 0 | 剩余次数/剩余私教课时 |
| `balance` | `DECIMAL(10,2)` | NOT NULL DEFAULT 0.00 | 储值余额 |
| `status` | `TEXT` | NOT NULL DEFAULT `'ACTIVE'` | `ACTIVE` / `FROZEN` / `LOST` / `EXPIRED` / `DEPLETED` |
| `frozen_at` | `TEXT` | NULL | 最近冻结日期（用于解冻顺延天数） |
| `remark` | `TEXT` | NULL | 冻结/挂失/补卡备注 |
| `created_at` | `TEXT` | NOT NULL | 创建时间 |
| `updated_at` | `TEXT` | NOT NULL | 更新时间 |

### 3.7 `course`、`course_schedule`、`course_booking`（团课三表）
- `course`：`id`, `course_name`, `category`, `difficulty`(`BEGINNER`/`INTERMEDIATE`/`ADVANCED`), `duration_minutes`, `default_capacity`, `description`, `status`(`ACTIVE`/`INACTIVE`), `created_at`, `updated_at`。
- `course_schedule`：`id`, `course_id`(FK), `coach_id`(FK), `room_name`, `schedule_date`, `start_time`, `end_time`, `max_capacity`, `booked_count`(DEFAULT 0), `status`(`SCHEDULED`/`ONGOING`/`FINISHED`/`CANCELLED`), `created_at`, `updated_at`。
- `course_booking`：`id`, `schedule_id`(FK), `member_id`(FK), `status`(`BOOKED`/`WAITLISTED`/`CHECKED_IN`/`NO_SHOW`/`CANCELLED`), `booked_at`, `checked_in_at`, `cancel_reason`, `updated_at`。

### 3.8 `private_training_booking`（私教预约与评价表）
- 字段：`id`, `member_id`(FK), `coach_id`(FK), `card_id`(FK→`member_card`), `training_date`, `start_time`, `end_time`, `status`(`PENDING`/`CONFIRMED`/`COMPLETED`/`CANCELLED`), `training_goal`, `coach_remark`, `rating`(1–5), `review_comment`, `created_at`, `updated_at`。

### 3.9 `checkin_record`（入场签到表）
- 字段：`id`, `member_id`(FK), `card_id`(FK→`member_card`), `check_in_time`, `check_out_time`, `duration_minutes`, `status`(`IN_GYM`/`CHECKED_OUT`), `operator_id`(FK→`sys_user`), `remark`。

### 3.10 `finance_transaction`（财务流水表）
- 字段：`id`, `tx_no`(UNIQUE), `member_id`(FK, 可空), `card_id`(FK, 可空), `tx_type`(`OPEN_CARD`/`RENEW_CARD`/`STORED_CONSUME`/`GOODS_RENTAL`/`REFUND`), `amount`(正数为收入/消费额，退款单独记录正数并标记 `REFUND`), `payment_method`(`CASH`/`WECHAT`/`ALIPAY`/`CARD_BALANCE`), `status`(`SUCCESS`/`REFUNDED`), `ref_tx_id`(退款关联原单 ID), `item_desc`, `operator_id`(FK→`sys_user`), `created_at`。

### 3.11 `announcement`、`sys_notification`、`feedback_record`、`audit_log`（运营与治理四表）
- `announcement`：`id`, `title`, `content`, `pinned`(0/1), `status`(`PUBLISHED`/`DRAFT`), `author_id`(FK), `published_at`, `updated_at`。
- `sys_notification`：`id`, `user_id`(FK), `title`, `content`, `biz_type`, `is_read`(0/1), `created_at`。
- `feedback_record`：`id`, `member_id`(FK), `category`, `title`, `content`, `status`(`PENDING`/`REPLIED`/`CLOSED`), `reply_content`, `replied_by`(FK), `replied_at`, `created_at`。
- `audit_log`：`id`, `operator_id`(FK), `operator_name`, `module`, `action`, `detail`, `created_at`。

---

## 4. 核心算法与业务规则详细说明

1. **BMI 自动计算**：`BMI = weightKg / ((heightCm / 100.0) ^ 2)`，保留 1 位小数（`RoundingMode.HALF_UP`）。
2. **会员等级自动跃迁**：每次办卡、续费或消费按 `1 元 = 1 积分` 累加会员积分：`< 1000` 为“普通会员”，`1000–2999` 为“银卡会员”，`3000–5999` 为“金卡会员”，`≥ 6000` 为“黑金会员”。
3. **期限卡冻结顺延算法**：冻结时记录 `frozen_at = LocalDate.now()`；解冻时计算 `frozenDays = ChronoUnit.DAYS.between(frozenAt, LocalDate.now())`（最小为 0），若 `end_date` 非空则 `end_date = end_date.plusDays(frozenDays)`，清空 `frozen_at` 并恢复 `ACTIVE`。
4. **排课时间冲突检测**：同一 `schedule_date` 下，若同一 `coach_id` 或同一 `room_name` 存在非 `CANCELLED` 排期满足 `existing.start_time < new.end_time AND new.start_time < existing.end_time`，则判定冲突并拒绝排课。
5. **储值消费与退款闭环**：
   - 储值卡消费时校验 `card.status == ACTIVE` 且 `card.balance >= amount`，原子扣减余额并写入 `STORED_CONSUME` 流水；
   - 管理员对 `SUCCESS` 流水执行退款时，先检查 `status != REFUNDED`（防重复退款），标记原单为 `REFUNDED` 并生成关联 `ref_tx_id` 的 `REFUND` 流水；若原单支付方式为 `CARD_BALANCE` 则同步退回 `member_card.balance`。
6. **标准 `.sql` 备份导出算法**：在只读快照查询下按表依赖顺序导出 `PRAGMA foreign_keys = OFF; BEGIN TRANSACTION;`、全部表 `DROP TABLE IF EXISTS` + `CREATE TABLE`、全部 `INSERT INTO`、全部 `CREATE INDEX` 与 `COMMIT; PRAGMA foreign_keys = ON;`，保证导出的 `.sql` 导入任意空白 SQLite 库时零外键顺序报错、100% 无损恢复。
