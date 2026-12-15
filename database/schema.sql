PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS sys_user (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('ADMIN', 'STAFF', 'COACH', 'MEMBER')),
    real_name TEXT NOT NULL,
    phone TEXT NOT NULL UNIQUE,
    email TEXT,
    avatar TEXT,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS member_profile (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL UNIQUE REFERENCES sys_user(id),
    member_no TEXT NOT NULL UNIQUE,
    gender TEXT NOT NULL DEFAULT 'UNKNOWN' CHECK (gender IN ('MALE', 'FEMALE', 'UNKNOWN')),
    birth_date TEXT,
    emergency_contact TEXT,
    health_note TEXT,
    level_name TEXT NOT NULL DEFAULT '普通会员',
    points INTEGER NOT NULL DEFAULT 0 CHECK (points >= 0),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'FROZEN', 'LOST', 'CANCELLED')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS coach_profile (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL UNIQUE REFERENCES sys_user(id),
    coach_no TEXT NOT NULL UNIQUE,
    specialty TEXT NOT NULL,
    certification TEXT,
    hourly_rate DECIMAL(10,2) NOT NULL DEFAULT 200.00 CHECK (hourly_rate >= 0),
    bio TEXT,
    avg_rating DECIMAL(3,2) NOT NULL DEFAULT 5.00 CHECK (avg_rating BETWEEN 1 AND 5),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS body_metric_record (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    coach_id INTEGER REFERENCES coach_profile(id),
    record_date TEXT NOT NULL,
    height_cm DECIMAL(5,1) NOT NULL CHECK (height_cm > 0),
    weight_kg DECIMAL(5,1) NOT NULL CHECK (weight_kg > 0),
    bmi DECIMAL(4,1) NOT NULL CHECK (bmi > 0),
    body_fat_rate DECIMAL(4,1) CHECK (body_fat_rate BETWEEN 0 AND 100),
    muscle_mass_kg DECIMAL(5,1) CHECK (muscle_mass_kg >= 0),
    basal_metabolism INTEGER CHECK (basal_metabolism > 0),
    remark TEXT,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS card_plan (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    plan_code TEXT NOT NULL UNIQUE,
    plan_name TEXT NOT NULL,
    card_type TEXT NOT NULL CHECK (card_type IN ('TIMES', 'MONTHLY', 'QUARTERLY', 'YEARLY', 'STORED_VALUE', 'PRIVATE_PACKAGE')),
    price DECIMAL(10,2) NOT NULL CHECK (price > 0),
    duration_days INTEGER NOT NULL DEFAULT 0 CHECK (duration_days >= 0),
    total_times INTEGER NOT NULL DEFAULT 0 CHECK (total_times >= 0),
    initial_balance DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (initial_balance >= 0),
    description TEXT,
    status TEXT NOT NULL DEFAULT 'ON_SALE' CHECK (status IN ('ON_SALE', 'OFF_SALE')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS member_card (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    card_no TEXT NOT NULL UNIQUE,
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    plan_id INTEGER NOT NULL REFERENCES card_plan(id),
    card_type TEXT NOT NULL CHECK (card_type IN ('TIMES', 'MONTHLY', 'QUARTERLY', 'YEARLY', 'STORED_VALUE', 'PRIVATE_PACKAGE')),
    start_date TEXT NOT NULL,
    end_date TEXT CHECK (end_date >= start_date),
    total_times INTEGER NOT NULL DEFAULT 0 CHECK (total_times >= 0),
    remaining_times INTEGER NOT NULL DEFAULT 0 CHECK (remaining_times BETWEEN 0 AND total_times),
    balance DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (balance >= 0),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'FROZEN', 'LOST', 'EXPIRED', 'DEPLETED')),
    frozen_at TEXT,
    remark TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS course (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    course_name TEXT NOT NULL,
    category TEXT NOT NULL,
    difficulty TEXT NOT NULL CHECK (difficulty IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED')),
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    default_capacity INTEGER NOT NULL CHECK (default_capacity > 0),
    description TEXT,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS course_schedule (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    course_id INTEGER NOT NULL REFERENCES course(id),
    coach_id INTEGER NOT NULL REFERENCES coach_profile(id),
    room_name TEXT NOT NULL,
    schedule_date TEXT NOT NULL,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL CHECK (end_time > start_time),
    max_capacity INTEGER NOT NULL CHECK (max_capacity > 0),
    booked_count INTEGER NOT NULL DEFAULT 0 CHECK (booked_count BETWEEN 0 AND max_capacity),
    status TEXT NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED', 'ONGOING', 'FINISHED', 'CANCELLED')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS course_booking (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    schedule_id INTEGER NOT NULL REFERENCES course_schedule(id),
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    status TEXT NOT NULL CHECK (status IN ('BOOKED', 'WAITLISTED', 'CHECKED_IN', 'NO_SHOW', 'CANCELLED')),
    booked_at TEXT NOT NULL,
    checked_in_at TEXT,
    cancel_reason TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS private_training_booking (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    coach_id INTEGER NOT NULL REFERENCES coach_profile(id),
    card_id INTEGER NOT NULL REFERENCES member_card(id),
    training_date TEXT NOT NULL,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL CHECK (end_time > start_time),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED')),
    training_goal TEXT,
    coach_remark TEXT,
    rating INTEGER CHECK (rating BETWEEN 1 AND 5),
    review_comment TEXT,
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS checkin_record (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    card_id INTEGER NOT NULL REFERENCES member_card(id),
    check_in_time TEXT NOT NULL,
    check_out_time TEXT,
    duration_minutes INTEGER CHECK (duration_minutes >= 0),
    status TEXT NOT NULL DEFAULT 'IN_GYM' CHECK (status IN ('IN_GYM', 'CHECKED_OUT')),
    operator_id INTEGER NOT NULL REFERENCES sys_user(id),
    remark TEXT
);

CREATE TABLE IF NOT EXISTS finance_transaction (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    tx_no TEXT NOT NULL UNIQUE,
    member_id INTEGER REFERENCES member_profile(id),
    card_id INTEGER REFERENCES member_card(id),
    tx_type TEXT NOT NULL CHECK (tx_type IN ('OPEN_CARD', 'RENEW_CARD', 'STORED_CONSUME', 'GOODS_RENTAL', 'REFUND')),
    amount DECIMAL(10,2) NOT NULL CHECK (amount > 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'WECHAT', 'ALIPAY', 'CARD_BALANCE')),
    status TEXT NOT NULL DEFAULT 'SUCCESS' CHECK (status IN ('SUCCESS', 'REFUNDED')),
    ref_tx_id INTEGER REFERENCES finance_transaction(id),
    item_desc TEXT,
    operator_id INTEGER NOT NULL REFERENCES sys_user(id),
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS announcement (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    pinned INTEGER NOT NULL DEFAULT 0 CHECK (pinned IN (0, 1)),
    status TEXT NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('PUBLISHED', 'DRAFT')),
    author_id INTEGER NOT NULL REFERENCES sys_user(id),
    published_at TEXT,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_notification (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES sys_user(id),
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    biz_type TEXT NOT NULL,
    is_read INTEGER NOT NULL DEFAULT 0 CHECK (is_read IN (0, 1)),
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS feedback_record (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL REFERENCES member_profile(id),
    category TEXT NOT NULL,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REPLIED', 'CLOSED')),
    reply_content TEXT,
    replied_by INTEGER REFERENCES sys_user(id),
    replied_at TEXT,
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS audit_log (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    operator_id INTEGER NOT NULL REFERENCES sys_user(id),
    operator_name TEXT NOT NULL,
    module TEXT NOT NULL,
    action TEXT NOT NULL,
    detail TEXT NOT NULL,
    created_at TEXT NOT NULL
);

-- UNIQUE 约束已为会员和教练的 user_id 建立索引。
CREATE INDEX IF NOT EXISTS idx_member_profile_status ON member_profile(status);
CREATE INDEX IF NOT EXISTS idx_body_metric_member_date ON body_metric_record(member_id, record_date);
CREATE INDEX IF NOT EXISTS idx_body_metric_coach ON body_metric_record(coach_id);
CREATE INDEX IF NOT EXISTS idx_member_card_member ON member_card(member_id);
CREATE INDEX IF NOT EXISTS idx_member_card_plan ON member_card(plan_id);
CREATE INDEX IF NOT EXISTS idx_member_card_status_end ON member_card(status, end_date);
CREATE INDEX IF NOT EXISTS idx_course_schedule_course ON course_schedule(course_id);
CREATE INDEX IF NOT EXISTS idx_course_schedule_coach_date ON course_schedule(coach_id, schedule_date);
CREATE INDEX IF NOT EXISTS idx_course_schedule_room_date ON course_schedule(room_name, schedule_date);
CREATE INDEX IF NOT EXISTS idx_course_booking_schedule_status ON course_booking(schedule_id, status, booked_at);
CREATE INDEX IF NOT EXISTS idx_course_booking_member ON course_booking(member_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_course_booking_live ON course_booking(schedule_id, member_id) WHERE status <> 'CANCELLED';
CREATE INDEX IF NOT EXISTS idx_private_training_member ON private_training_booking(member_id);
CREATE INDEX IF NOT EXISTS idx_private_training_coach_date ON private_training_booking(coach_id, training_date);
CREATE INDEX IF NOT EXISTS idx_private_training_card ON private_training_booking(card_id);
CREATE INDEX IF NOT EXISTS idx_checkin_member ON checkin_record(member_id);
CREATE INDEX IF NOT EXISTS idx_checkin_card ON checkin_record(card_id);
CREATE INDEX IF NOT EXISTS idx_checkin_operator ON checkin_record(operator_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_checkin_open ON checkin_record(member_id) WHERE check_out_time IS NULL;
CREATE INDEX IF NOT EXISTS idx_finance_member ON finance_transaction(member_id);
CREATE INDEX IF NOT EXISTS idx_finance_card ON finance_transaction(card_id);
CREATE INDEX IF NOT EXISTS idx_finance_operator ON finance_transaction(operator_id);
CREATE INDEX IF NOT EXISTS idx_finance_ref ON finance_transaction(ref_tx_id);
CREATE INDEX IF NOT EXISTS idx_finance_created ON finance_transaction(created_at);
CREATE INDEX IF NOT EXISTS idx_announcement_author ON announcement(author_id);
CREATE INDEX IF NOT EXISTS idx_notification_user_read ON sys_notification(user_id, is_read);
CREATE INDEX IF NOT EXISTS idx_feedback_member ON feedback_record(member_id);
CREATE INDEX IF NOT EXISTS idx_feedback_replier ON feedback_record(replied_by);
CREATE INDEX IF NOT EXISTS idx_audit_operator_created ON audit_log(operator_id, created_at);

CREATE TABLE IF NOT EXISTS gym_store (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    store_code TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    address TEXT NOT NULL,
    business_hours TEXT NOT NULL,
    phone TEXT NOT NULL,
    max_capacity INTEGER NOT NULL DEFAULT 80 CHECK (max_capacity > 0),
    description TEXT,
    status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS gym_equipment (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    store_id INTEGER NOT NULL REFERENCES gym_store(id) ON DELETE CASCADE,
    equipment_code TEXT NOT NULL UNIQUE,
    equipment_name TEXT NOT NULL,
    zone_name TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'IN_USE', 'MAINTENANCE')),
    remark TEXT,
    updated_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_gym_equipment_store_status ON gym_equipment(store_id, status);
