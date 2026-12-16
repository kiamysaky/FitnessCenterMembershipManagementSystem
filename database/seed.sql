-- 演示数据随首次初始化日期生成，便于展示当周排课和月度趋势。
INSERT INTO sys_user (id, username, password_hash, role, real_name, phone, created_at, updated_at)
SELECT id, username, password_hash, role, real_name, phone,
       strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-160 days'),
       strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')
FROM (
    SELECT 1 AS id, 'admin' AS username, '$2a$10$VHPohadODWQnU.JkdRbuh.itggozDgVEACk0QPgR3EdydhGL.CFqq' AS password_hash, 'ADMIN' AS role, '张明' AS real_name, '13800138001' AS phone
    UNION ALL SELECT 2, 'staff', '$2a$10$6.5hS2bguNBX9F4hPl9mSOd.cGeN6MNiQGUvc8Ybs2UyB8q66qUga', 'STAFF', '林小雨', '13800138002'
    UNION ALL SELECT 3, 'coach1', '$2a$10$hlQwEaenLmK/bqA2pZ5uW.vz0cIeKnHaE8ltRQZ71pfQ0lqRFALQ6', 'COACH', '陈浩', '13800138003'
    UNION ALL SELECT 4, 'coach2', '$2a$10$JEDNCGasdtMRSF5lwEjoCeB6RneAcJEu.iz3JwcFEwhvx0qSlB6MK', 'COACH', '苏婉', '13800138004'
    UNION ALL SELECT 5, 'member1', '$2a$10$4g6Ezc0maoOUgIBIYf757.nH4NMZbSH1WlxkgCmCVlvmB76SpGKIy', 'MEMBER', '李华', '13800138005'
    UNION ALL SELECT 6, 'member2', '$2a$10$9vNyAUxDjouXw7DUtXTQ8u2tA1scJnt9s7bOHbMv7Izn4/tjfWcj6', 'MEMBER', '王芳', '13800138006'
    UNION ALL SELECT 7, 'member3', '$2a$10$/55nxJe0CbmrtngtBth51e7aQTSxdN7wsMeGw2zyvwLQw719V5vXa', 'MEMBER', '赵磊', '13800138007'
);

INSERT INTO member_profile
    (id, user_id, member_no, gender, birth_date, emergency_contact, health_note, points, level_name, created_at, updated_at)
VALUES
    (1, 5, 'M20260001', 'MALE', '1997-06-18', '李晴 13800138101', '训练前充分热身', 1450, '银卡会员', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-150 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 6, 'M20260002', 'FEMALE', '1995-09-12', '王晨 13800138102', '关注腰背稳定', 3298, '金卡会员', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-110 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, 7, 'M20260003', 'MALE', '2001-02-07', '赵宁 13800138103', NULL, 499, '普通会员', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-48 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO coach_profile
    (id, user_id, coach_no, specialty, certification, hourly_rate, bio, avg_rating, created_at, updated_at)
VALUES
    (1, 3, 'C2026001', '减脂塑形,力量训练', '国家健身教练职业资格', 260, '擅长新手力量训练与体态评估。', 4.90, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-160 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 4, 'C2026002', '瑜伽,普拉提', 'RYT200 瑜伽教练', 230, '以呼吸节奏和动作质量为核心。', 4.95, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-160 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO body_metric_record
    (member_id, coach_id, record_date, height_cm, weight_kg, bmi, body_fat_rate, muscle_mass_kg, basal_metabolism, remark, created_at)
VALUES
    (1, 1, date('now', '+8 hours', '-72 days'), 175.0, 75.6, 24.7, 23.0, 31.5, 1680, '建立体测基线', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-72 days')),
    (1, 1, date('now', '+8 hours', '-38 days'), 175.0, 73.0, 23.8, 21.8, 31.8, 1660, '保持每周两次力量训练', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-38 days')),
    (1, 1, date('now', '+8 hours', '-6 days'), 175.0, 70.0, 22.9, 20.2, 32.0, 1640, '阶段目标达成', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-6 days')),
    (2, 2, date('now', '+8 hours', '-46 days'), 164.0, 59.4, 22.1, 26.5, 23.0, 1310, '建议增加核心稳定训练', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-46 days')),
    (2, 2, date('now', '+8 hours', '-8 days'), 164.0, 57.2, 21.3, 25.1, 23.4, 1300, '动作控制改善', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days')),
    (3, 1, date('now', '+8 hours', '-20 days'), 182.0, 78.5, 23.7, 20.0, 34.2, 1750, '保持有氧耐力训练', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-20 days'));

INSERT INTO card_plan
    (id, plan_code, plan_name, card_type, price, duration_days, total_times, initial_balance, description, created_at, updated_at)
VALUES
    (1, 'T10', '十次健身卡', 'TIMES', 399, 0, 10, 0, '十次入场核销，长期有效', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 'M30', '畅练月卡', 'MONTHLY', 299, 30, 0, 0, '30 天不限次入场', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, 'Q90', '进阶季卡', 'QUARTERLY', 799, 90, 0, 0, '90 天不限次入场', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (4, 'Y365', '全能年卡', 'YEARLY', 2399, 365, 0, 0, '365 天不限次入场', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (5, 'SV500', '运动储值卡', 'STORED_VALUE', 500, 0, 0, 550, '首次储值 500 元赠送 50 元', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (6, 'PT8', '私教八课包', 'PRIVATE_PACKAGE', 1680, 90, 8, 0, '90 天内预约八节一对一私教课', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO member_card
    (id, card_no, member_id, plan_id, card_type, start_date, end_date, total_times, remaining_times, balance, status, created_at, updated_at)
VALUES
    (1, 'MC20260001', 1, 2, 'MONTHLY', date('now', '+8 hours', '-25 days'), date('now', '+8 hours', '+5 days'), 0, 0, 0, 'ACTIVE', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-25 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 'MC20260002', 2, 5, 'STORED_VALUE', date('now', '+8 hours', '-70 days'), NULL, 0, 0, 80.50, 'ACTIVE', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-70 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, 'MC20260003', 3, 1, 'TIMES', date('now', '+8 hours', '-45 days'), NULL, 10, 3, 0, 'ACTIVE', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-45 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (4, 'MC20260004', 2, 6, 'PRIVATE_PACKAGE', date('now', '+8 hours', '-46 days'), date('now', '+8 hours', '+44 days'), 8, 7, 0, 'ACTIVE', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-46 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (5, 'MC20260005', 1, 3, 'QUARTERLY', date('now', '+8 hours', '-140 days'), date('now', '+8 hours', '-50 days'), 0, 0, 0, 'EXPIRED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-140 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (6, 'MC20260006', 2, 4, 'YEARLY', date('now', '+8 hours', '-105 days'), date('now', '+8 hours', '+260 days'), 0, 0, 0, 'ACTIVE', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-105 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO course (id, course_name, category, difficulty, duration_minutes, default_capacity, description, created_at, updated_at)
VALUES
    (1, '全身燃脂 HIIT', '燃脂', 'INTERMEDIATE', 45, 16, '间歇训练与基础力量结合', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, '舒缓流动瑜伽', '瑜伽', 'BEGINNER', 60, 20, '适合初学者的柔韧与呼吸练习', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, '普拉提核心训练', '普拉提', 'BEGINNER', 50, 12, '强化核心控制与脊柱稳定', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (4, '基础力量循环', '力量', 'BEGINNER', 50, 12, '掌握深蹲、推举与划船', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO course_schedule
    (id, course_id, coach_id, room_name, schedule_date, start_time, end_time, max_capacity, booked_count, status, created_at, updated_at)
VALUES
    (1, 1, 1, '团课厅 A', date('now', '+8 hours', '+1 day'), '18:30', '19:15', 16, 2, 'SCHEDULED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 2, 2, '瑜伽室', date('now', '+8 hours', '+2 days'), '19:00', '20:00', 1, 1, 'SCHEDULED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, 3, 2, '瑜伽室', date('now', '+8 hours', '-8 days'), '17:30', '18:20', 12, 1, 'FINISHED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-15 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days')),
    (4, 4, 1, '团课厅 A', date('now', '+8 hours', '+3 days'), '18:30', '19:20', 12, 0, 'SCHEDULED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO course_booking (schedule_id, member_id, status, booked_at, checked_in_at, updated_at)
VALUES
    (1, 1, 'BOOKED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (1, 3, 'BOOKED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 2, 'BOOKED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-1 hour'), NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-1 hour')),
    (2, 1, 'WAITLISTED', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (3, 2, 'CHECKED_IN', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-10 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days'));

INSERT INTO private_training_booking
    (member_id, coach_id, card_id, training_date, start_time, end_time, status, training_goal, coach_remark, rating, review_comment, created_at, updated_at)
VALUES
    (2, 2, 4, date('now', '+8 hours', '-16 days'), '14:00', '15:00', 'COMPLETED', '改善核心控制', '完成呼吸与骨盆稳定练习', 5, '讲解清晰，难度合适。', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-20 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-16 days')),
    (2, 2, 4, date('now', '+8 hours', '+4 days'), '14:00', '15:00', 'CONFIRMED', '进阶核心训练', NULL, NULL, NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO checkin_record (member_id, card_id, check_in_time, check_out_time, duration_minutes, status, operator_id, remark)
VALUES
    (1, 1, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-4 days', '-70 minutes'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-4 days'), 70, 'CHECKED_OUT', 2, '常规入场'),
    (2, 6, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days', '-55 minutes'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days'), 55, 'CHECKED_OUT', 2, '团课热身'),
    (3, 3, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-20 minutes'), NULL, NULL, 'IN_GYM', 2, '次卡入场');

INSERT INTO finance_transaction (id, tx_no, member_id, card_id, tx_type, amount, payment_method, status, item_desc, operator_id, created_at)
VALUES
    (1, 'DEMO-TX-001', 1, 5, 'OPEN_CARD', 799, 'WECHAT', 'SUCCESS', '开通进阶季卡', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-140 days')),
    (2, 'DEMO-TX-002', 2, 6, 'OPEN_CARD', 2399, 'ALIPAY', 'SUCCESS', '开通全能年卡', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-105 days')),
    (3, 'DEMO-TX-003', 2, 2, 'OPEN_CARD', 500, 'WECHAT', 'SUCCESS', '开通运动储值卡', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-70 days')),
    (4, 'DEMO-TX-004', 2, 4, 'OPEN_CARD', 1680, 'ALIPAY', 'SUCCESS', '购买私教八课包', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-46 days')),
    (5, 'DEMO-TX-005', 3, 3, 'OPEN_CARD', 399, 'CASH', 'SUCCESS', '开通十次健身卡', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-45 days')),
    (6, 'DEMO-TX-006', 1, 1, 'OPEN_CARD', 299, 'WECHAT', 'SUCCESS', '开通畅练月卡', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-25 days')),
    (7, 'DEMO-TX-007', 2, 2, 'STORED_CONSUME', 469.50, 'CARD_BALANCE', 'SUCCESS', '运动用品与补给组合', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-9 days')),
    (8, 'DEMO-TX-008', 3, NULL, 'GOODS_RENTAL', 20, 'CASH', 'REFUNDED', '瑜伽垫租借', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-4 days')),
    (9, 'DEMO-TX-009', 3, NULL, 'GOODS_RENTAL', 100, 'WECHAT', 'SUCCESS', '训练器材租借', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days'));

INSERT INTO finance_transaction (tx_no, member_id, tx_type, amount, payment_method, ref_tx_id, item_desc, operator_id, created_at)
VALUES ('DEMO-TX-010', 3, 'REFUND', 20, 'CASH', 8, '租借取消退款', 1, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-3 days'));

INSERT INTO announcement (title, content, pinned, status, author_id, published_at, updated_at)
VALUES
    ('场馆开放时间', '场馆每日 07:00–22:00 开放，闭馆前半小时停止入场。', 1, 'PUBLISHED', 1, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-8 days')),
    ('团课报名提醒', '报名后请提前十分钟到场，无法到场时请在开课前取消。', 0, 'PUBLISHED', 2, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days')),
    ('器械维护安排', '维护期间部分力量器械将暂停使用。', 0, 'DRAFT', 1, NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO sys_notification (user_id, title, content, biz_type, created_at)
VALUES
    (5, '月卡即将到期', '您的畅练月卡还有 5 天到期。', 'CARD_EXPIRING', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (6, '私教预约已确认', '您的核心训练预约已由教练确认。', 'PRIVATE_TRAINING', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

INSERT INTO feedback_record (member_id, category, title, content, status, reply_content, replied_by, replied_at, created_at)
VALUES
    (1, '设施建议', '增加拉伸区提示', '建议在拉伸区增加热身动作示意。', 'REPLIED', '感谢建议，我们已安排制作示意图。', 1, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-2 days'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-5 days')),
    (2, '课程建议', '增加工作日晚间瑜伽', '希望增加一个晚间初级瑜伽时段。', 'PENDING', NULL, NULL, NULL, strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-1 day'));

INSERT INTO audit_log (operator_id, operator_name, module, action, detail, created_at)
VALUES
    (2, '林小雨', 'MEMBER_CARD', 'OPEN_CARD', '为会员 1 开通畅练月卡', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-25 days')),
    (1, '张明', 'FINANCE', 'REFUND', '原流水 DEMO-TX-008 已退款', strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours', '-3 days'));

-- seed:gym_store
INSERT INTO gym_store (id, store_code, store_name, address, business_hours, phone, max_capacity, description, status, created_at, updated_at)
VALUES
    (1, 'GG01', '光谷核心旗舰店', '武汉市洪山区珞喻路 888 号 3 层', '07:00–22:00', '027-55500101', 120, '配备有氧器械、力量训练区和自由重量区，提供团课与私教服务。', 'OPEN',
     strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')),
    (2, 'DH02', '东湖活力分店', '武汉市武昌区东湖路 168 号 2 层', '07:00–22:00', '027-55500102', 80, '邻近东湖绿道，设有室内骑行和自由重量训练区。', 'OPEN',
     strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'), strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours'));

WITH devices(id, store_id, equipment_code, equipment_name, zone_name, status, remark) AS (
    VALUES
        (1, 1, 'GG-001', '跑步机 01', '有氧区', 'AVAILABLE', NULL),
        (2, 1, 'GG-002', '椭圆机 01', '有氧区', 'IN_USE', NULL),
        (3, 1, 'GG-003', '坐姿推胸机', '力量区', 'AVAILABLE', NULL),
        (4, 1, 'GG-004', '高位下拉机', '力量区', 'MAINTENANCE', '更换钢索'),
        (5, 1, 'GG-005', '深蹲架 01', '自由重量区', 'AVAILABLE', NULL),
        (6, 1, 'GG-006', '卧推凳 01', '自由重量区', 'AVAILABLE', NULL),
        (7, 2, 'DH-001', '跑步机 01', '有氧区', 'MAINTENANCE', '跑带保养'),
        (8, 2, 'DH-002', '动感单车 01', '有氧区', 'AVAILABLE', NULL),
        (9, 2, 'DH-003', '腿举机', '力量区', 'AVAILABLE', NULL),
        (10, 2, 'DH-004', '坐姿划船机', '力量区', 'AVAILABLE', NULL),
        (11, 2, 'DH-005', '深蹲架 01', '自由重量区', 'AVAILABLE', NULL),
        (12, 2, 'DH-006', '可调哑铃凳', '自由重量区', 'AVAILABLE', NULL)
)
INSERT INTO gym_equipment (id, store_id, equipment_code, equipment_name, zone_name, status, remark, updated_at)
SELECT id, store_id, equipment_code, equipment_name, zone_name, status, remark,
       strftime('%Y-%m-%dT%H:%M:%S+08:00', 'now', '+8 hours')
FROM devices;
