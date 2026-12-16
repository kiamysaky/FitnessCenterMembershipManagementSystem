package com.fitness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.common.BusinessTime;
import com.fitness.config.SqliteConfig;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 使用独立的 SQLite 文件和真实请求验收业务事务、角色权限和数据备份。 */
@SpringBootTest
@AutoConfigureMockMvc
class BusinessBackendIntegrationTest {
    private static final String API = "/api/v1";
    private static final String AUTH = API + "/auth";
    private static final String COURSES = API + "/courses";
    private static final String SCHEDULES = API + "/schedules";
    private static final String BOOKINGS = API + "/course-bookings";
    private static final String COACHES = API + "/coaches";
    private static final String COACH_HOME = API + "/coach-workbench";
    private static final String WORKBENCH = COACH_HOME + "/summary";
    private static final String STUDENTS = COACH_HOME + "/students";
    private static final String CONSUME = SCHEDULES + "/{id}/consume-checkin";
    private static final String TRAINING = API + "/private-trainings";
    private static final String CHECKINS = API + "/checkins";
    private static final String TRANSACTIONS = API + "/transactions";
    private static final String ANNOUNCEMENTS = API + "/announcements";
    private static final String NOTIFICATIONS = API + "/notifications";
    private static final String FEEDBACK = API + "/feedbacks";
    private static final String DASHBOARD = API + "/dashboard/overview";
    private static final String EXPORTS = API + "/exports";
    private static final String SYSTEM = API + "/system";
    private static final String BACKUP = SYSTEM + "/backup/sql";
    private static final String STORES = API + "/stores";
    private static final String EQUIPMENTS = STORES + "/{id}/equipments";
    private static final String EQUIPMENT_STATUS = API + "/equipments/{id}/status";
    private static final List<String> CORE_TABLES = List.of("sys_user", "member_profile", "coach_profile", "body_metric_record",
            "card_plan", "member_card", "course", "course_schedule", "course_booking", "private_training_booking",
            "checkin_record", "finance_transaction", "announcement", "sys_notification", "feedback_record", "audit_log");
    private static final List<String> TABLES = Stream.concat(CORE_TABLES.stream(),
            Stream.of("gym_store", "gym_equipment")).toList();

    @TempDir
    static Path testDirectory;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("fitness.sqlite.path", () -> testDirectory.resolve("business.db").toString());
        registry.add("fitness.jwt.secret", () -> "fitness-business-test-only-signing-key-longer-than-32-bytes");
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired BusinessTime time;
    @Autowired @Qualifier("databaseInitializer") ApplicationRunner initializer;

    private static String admin;
    private static String staff;
    private static String coach1;
    private static String coach2;
    private static String member1;
    private static String member2;
    private static String member3;

    @BeforeAll
    static void loginDemoAccounts(@Autowired MockMvc mvc, @Autowired ObjectMapper json) throws Exception {
        admin = login(mvc, json, "admin");
        staff = login(mvc, json, "staff");
        coach1 = login(mvc, json, "coach1");
        coach2 = login(mvc, json, "coach2");
        member1 = login(mvc, json, "member1");
        member2 = login(mvc, json, "member2");
        member3 = login(mvc, json, "member3");
    }

    @BeforeEach
    void restoreSeedFixtures() throws Exception {
        for (String table : TABLES.reversed()) {
            jdbc.update("DELETE FROM " + table);
        }
        jdbc.update("DELETE FROM sqlite_sequence");
        initializer.run(new DefaultApplicationArguments());
    }

    @Test
    @DisplayName("TC-CRS-01 教练和教室分别防冲突，相邻时段、编辑和删除可用")
    void courseAndScheduleManagement() throws Exception {
        Map<String, Object> course = Map.of("courseName", "体能训练", "category", "力量",
                "difficulty", "BEGINNER", "durationMinutes", 50, "defaultCapacity", 12);
        send(post(COURSES), member1, course).andExpect(status().isForbidden());
        long courseId = id(send(post(COURSES), staff, course));
        Map<String, Object> edited = Map.of("courseName", "进阶体能训练", "category", "力量",
                "difficulty", "ADVANCED", "durationMinutes", 50, "defaultCapacity", 12);
        send(put(COURSES + "/" + courseId), staff, edited).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseName").value("进阶体能训练"));
        send(get(COURSES).param("category", "力量"), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + courseId + ")]", hasSize(1)));

        LocalDate day = time.today().plusDays(10);
        long scheduleId = id(send(post(SCHEDULES), staff, slot(courseId, 1, "泛练室", day, "09:00", "10:00", 2)));
        send(post(SCHEDULES), staff, slot(courseId, 1, "其他教室", day, "09:30", "10:30", 2))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("教练在该时段已有排课冲突"));
        send(post(SCHEDULES), staff, slot(courseId, 2, "泛练室", day, "09:30", "10:30", 2))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("教室在该时段已有排课冲突"));
        send(post(SCHEDULES), staff, slot(courseId, 2, "泛练室", day, "10:00:00", "11:00", 2))
                .andExpect(status().isOk());
        send(post(SCHEDULES), staff, slot(courseId, 2, "其他教室", day, "10:00", "10:00", 2))
                .andExpect(status().isBadRequest());
        send(put(SCHEDULES + "/" + scheduleId), staff, slot(courseId, 1, "泛练室", day, "09:00", "10:00", 3))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.maxCapacity").value(3));
        send(get(SCHEDULES).param("startDate", day.toString()).param("endDate", day.toString()), member1)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data", hasSize(2)));
        send(delete(SCHEDULES + "/" + scheduleId), staff).andExpect(status().isOk());
        assertThat(text("SELECT status FROM course_schedule WHERE id = ?", scheduleId)).isEqualTo("CANCELLED");
        send(get(SYSTEM + "/audit-logs").param("action", "DELETE"), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].module").value("COURSE_SCHEDULE"));
        send(delete(COURSES + "/" + courseId), staff).andExpect(status().isOk());
        assertThat(text("SELECT status FROM course WHERE id = ?", courseId)).isEqualTo("INACTIVE");
    }

    @Test
    @DisplayName("TC-CRS-02～04 满员、重复、候补 FIFO、通知与预约数据隔离")
    void capacityPromotionAndOwnership() throws Exception {
        long schedule = createSlot(1, "预约厅", time.today().plusDays(8), 1);
        JsonNode book = data(book(schedule, member1, false));
        long first = book.path("id").asLong();
        assertThat(book.path("status").asText()).isEqualTo("BOOKED");
        assertThat(book.path("bookedCount").asInt()).isEqualTo(1);
        book(schedule, member1, false).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("已预约过该课程")));
        book(schedule, member2, false).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("课程名额已满"));
        JsonNode waiting = data(book(schedule, member2, true));
        long second = waiting.path("id").asLong();
        assertThat(waiting.path("status").asText()).isEqualTo("WAITLISTED");
        long third = id(book(schedule, member3, true));
        send(get(BOOKINGS).param("memberId", "2"), member1).andExpect(status().isForbidden());
        send(post(BOOKINGS + "/" + first + "/cancel"), member2).andExpect(status().isForbidden());
        send(post(BOOKINGS + "/" + second + "/checkin"), coach1).andExpect(status().isBadRequest());
        send(post(BOOKINGS + "/" + first + "/cancel"), member1, Map.of("reason", "时间调整"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.bookedCount").value(1));
        assertThat(text("SELECT status FROM course_booking WHERE id = ?", second)).isEqualTo("BOOKED");
        assertThat(text("SELECT status FROM course_booking WHERE id = ?", third)).isEqualTo("WAITLISTED");
        send(get(NOTIFICATIONS), member2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.bizType == 'COURSE_WAITLIST')]", hasSize(1)));
        send(post(BOOKINGS + "/" + second + "/cancel"), member2).andExpect(status().isOk());
        assertThat(text("SELECT status FROM course_booking WHERE id = ?", third)).isEqualTo("BOOKED");
        send(post(BOOKINGS + "/" + third + "/cancel"), member3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookedCount").value(0));
    }

    @Test
    @DisplayName("团课签到、缺席、出勤统计和不可用会员卡")
    void attendanceAndCardValidation() throws Exception {
        LocalDate day = time.today().plusDays(8);
        long schedule = createSlot(1, "签到厅", day, 4);
        long first = id(book(schedule, member1, false));
        long second = id(book(schedule, member2, false));
        jdbc.update("UPDATE member_card SET status = 'FROZEN' WHERE id = 3");
        book(schedule, member3, false).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("暂无有效未冻结会员卡"));
        jdbc.update("UPDATE member_profile SET status = 'FROZEN' WHERE id = 3");
        book(schedule, member3, false).andExpect(status().isBadRequest());
        send(post(BOOKINGS + "/" + first + "/checkin"), coach2).andExpect(status().isForbidden());
        send(post(BOOKINGS + "/" + first + "/checkin"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.data.checkedInAt").isNotEmpty());
        send(post(BOOKINGS + "/" + first + "/checkin"), staff).andExpect(status().isBadRequest());
        send(post(BOOKINGS + "/" + second + "/checkin"), staff, Map.of("status", "NO_SHOW"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("NO_SHOW"));
        send(get(SCHEDULES).param("startDate", day.toString()), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].checkedInCount").value(1))
                .andExpect(jsonPath("$.data[0].noShowCount").value(1))
                .andExpect(jsonPath("$.data[0].attendanceRate").value(0.5));
    }

    @Test
    @DisplayName("并发预约同一最后名额只确认一条预约")
    void concurrentCourseBookingKeepsCapacity() throws Exception {
        long schedule = createSlot(1, "并发预约厅", time.today().plusDays(8), 1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            List<Callable<String>> requests = List.of(
                    () -> data(book(schedule, member1, true)).path("status").asText(),
                    () -> data(book(schedule, member2, true)).path("status").asText());
            var results = executor.invokeAll(requests);
            assertThat(List.of(results.get(0).get(), results.get(1).get()))
                    .containsExactlyInAnyOrder("BOOKED", "WAITLISTED");
        }
        assertThat(number("SELECT booked_count FROM course_schedule WHERE id = ?", schedule)).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-PT-01 私教包余额、教练团课和私教冲突、跨角色访问")
    void privateTrainingValidatesPackageAndSchedule() throws Exception {
        LocalDate day = time.today().plusDays(10);
        send(post(TRAINING), member1, training(1, day, "09:00", "10:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("暂无可用私教课包或剩余课时不足"));
        createSlot(1, "团课与私教冲突厅", day, 2);
        send(post(TRAINING), member2, training(1, day, "09:30", "10:30"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("冲突")));
        long appointment = id(send(post(TRAINING), member2, training(1, day, "10:00", "11:00")));
        send(post(TRAINING), member2, training(1, day, "10:30", "11:30"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("冲突")));
        send(post(SCHEDULES), staff, slot(1, 1, "另一教室", day, "10:30", "11:30", 2))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value(containsString("冲突")));
        send(post(TRAINING + "/" + appointment + "/confirm"), coach2).andExpect(status().isForbidden());
        send(post(TRAINING + "/" + appointment + "/cancel"), member1).andExpect(status().isForbidden());
        send(get(TRAINING).param("coachId", "1"), coach2).andExpect(status().isForbidden());
        send(post(TRAINING + "/" + appointment + "/cancel"), member2).andExpect(status().isOk());
        send(post(TRAINING), member2, training(1, day, "10:00", "11:00")).andExpect(status().isOk());
        jdbc.update("UPDATE member_card SET remaining_times = 0 WHERE id = 4");
        send(post(TRAINING), member2, training(1, day, "12:00", "13:00")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-PT-02 确认、核销、一次性评价和教练工作台聚合")
    void privateTrainingLifecycleAndWorkbench() throws Exception {
        LocalDate day = time.today().plusDays(10);
        long schedule = createSlot(1, "工作台团课厅", day, 2);
        long booking = id(book(schedule, member1, false));
        send(post(BOOKINGS + "/" + booking + "/checkin"), coach1).andExpect(status().isOk());
        send(put(SCHEDULES + "/" + schedule), staff, Map.of("courseId", 1, "coachId", 1, "roomName", "工作台团课厅",
                "scheduleDate", day, "startTime", "09:00", "endTime", "10:00", "maxCapacity", 2, "status", "FINISHED"))
                .andExpect(status().isOk());

        long appointment = id(send(post(TRAINING), member2, training(1, day, "15:00", "16:00")));
        long remaining = number("SELECT remaining_times FROM member_card WHERE id = 4");
        String complete = TRAINING + "/" + appointment + "/complete";
        String rate = TRAINING + "/" + appointment + "/rate";
        Map<String, Object> remark = Map.of("coachRemark", "完成核心稳定练习");
        send(post(complete), coach1, remark).andExpect(status().isBadRequest());
        send(post(TRAINING + "/" + appointment + "/confirm"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        send(get(NOTIFICATIONS), member2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.title == '私教预约已确认')]", hasSize(2)));
        send(post(rate), member2, Map.of("rating", 4)).andExpect(status().isBadRequest());
        send(post(complete), coach1, remark).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.coachRemark").value("完成核心稳定练习"));
        send(post(complete), coach1, remark).andExpect(status().isBadRequest());
        assertThat(number("SELECT remaining_times FROM member_card WHERE id = 4")).isEqualTo(remaining - 1);
        send(post(rate), member1, Map.of("rating", 4)).andExpect(status().isForbidden());
        send(post(rate), member2, Map.of("rating", 6)).andExpect(status().isBadRequest());
        send(post(rate), member2, Map.of("rating", 4, "reviewComment", "循序渐进")).andExpect(status().isOk());
        send(post(rate), member2, Map.of("rating", 2)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该私教预约已评价"));
        assertThat(money("SELECT avg_rating FROM coach_profile WHERE id = 1")).isEqualByComparingTo("4.00");
        send(get(WORKBENCH).param("weekStart", day.toString()).param("month", YearMonth.from(day).toString()), coach1)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseSchedules[?(@.id == " + schedule + ")]", hasSize(1)))
                .andExpect(jsonPath("$.data.privateTrainings[?(@.id == " + appointment + ")]", hasSize(1)))
                .andExpect(jsonPath("$.data.students[?(@.id == 2)]", hasSize(1)))
                .andExpect(jsonPath("$.data.completedGroupLessons").value(1))
                .andExpect(jsonPath("$.data.completedPrivateLessons").value(1))
                .andExpect(jsonPath("$.data.studentVisits").value(2))
                .andExpect(jsonPath("$.data.avgRating").value(4))
                .andExpect(jsonPath("$.data.monthlyAvgRating").value(4));
        send(get(WORKBENCH).param("coachId", "2"), coach1).andExpect(status().isForbidden());
        send(get(WORKBENCH).param("coachId", "1"), admin).andExpect(status().isOk());
    }

    @Test
    @DisplayName("教练首页仅统计今日未取消课程，待办包含跨日团课和待确认、已确认私教")
    void coachTodayAndReminders() throws Exception {
        String today = time.today().toString();
        jdbc.update("UPDATE course_schedule SET schedule_date = ? WHERE id = 1", today);
        jdbc.update("UPDATE course_schedule SET schedule_date = ?, status = 'CANCELLED' WHERE id = 4", today);
        jdbc.update("UPDATE private_training_booking SET coach_id = 1, training_date = ? WHERE id = 2", today);
        jdbc.update("UPDATE private_training_booking SET coach_id = 1, training_date = ?, status = 'CANCELLED' WHERE id = 1", today);
        long pending = id(send(post(TRAINING), member2, training(1, time.today().plusDays(8), "10:00", "11:00")));
        send(get(COACH_HOME + "/today"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.date").value(today))
                .andExpect(jsonPath("$.data.coach.username").value("coach1"))
                .andExpect(jsonPath("$.data.todayGroupCount").value(1))
                .andExpect(jsonPath("$.data.todayPrivateCount").value(1))
                .andExpect(jsonPath("$.data.todayTotalCourses").value(2))
                .andExpect(jsonPath("$.data.todaySchedules[*].id", contains(1)))
                .andExpect(jsonPath("$.data.todayPrivateTrainings[*].id", contains(2)))
                .andExpect(jsonPath("$.data.pendingConsumeCount").value(3))
                .andExpect(jsonPath("$.data.pendingReminders[*].type", contains("PRIVATE", "GROUP", "PRIVATE")))
                .andExpect(jsonPath("$.data.pendingReminders[*].targetId", contains(2, 1, (int) pending)))
                .andExpect(jsonPath("$.data.pendingReminders[*].pendingCount", contains(1, 2, 1)))
                .andExpect(jsonPath("$.data.pendingReminders[0].title").value(containsString("王芳")))
                .andExpect(jsonPath("$.data.pendingReminders[0].title").value(containsString("进阶核心训练")))
                .andExpect(jsonPath("$.data.pendingReminders[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.pendingReminders[1].title").value("全身燃脂 HIIT"))
                .andExpect(jsonPath("$.data.pendingReminders[1].roomName").value("团课厅 A"))
                .andExpect(jsonPath("$.data.pendingReminders[1].startTime").value("18:30"))
                .andExpect(jsonPath("$.data.pendingReminders[2].status").value("PENDING"));
    }

    @Test
    @DisplayName("个人资料完整且不含口令，工作台限制本人或指定教练的管理员访问")
    void coachProfileAndScope() throws Exception {
        for (String path : List.of("/today", "/profile", "/students", "/students/2")) {
            send(get(COACH_HOME + path).param("coachId", "2"), coach1).andExpect(status().isForbidden());
            send(get(COACH_HOME + path), member1).andExpect(status().isForbidden());
            send(get(COACH_HOME + path), staff).andExpect(status().isForbidden());
            send(get(COACH_HOME + path), admin).andExpect(status().isBadRequest());
            send(get(COACH_HOME + path).param("coachId", "2"), admin).andExpect(status().isOk());
        }
        send(get(COACH_HOME + "/profile"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coachId").value(1)).andExpect(jsonPath("$.data.userId").value(3))
                .andExpect(jsonPath("$.data.username").value("coach1")).andExpect(jsonPath("$.data.realName").value("陈浩"))
                .andExpect(jsonPath("$.data.phone").value("13800138003"))
                .andExpect(jsonPath("$.data.coachNo").value("C2026001"))
                .andExpect(jsonPath("$.data.specialty").value("减脂塑形,力量训练"))
                .andExpect(jsonPath("$.data.certification").value("国家健身教练职业资格"))
                .andExpect(jsonPath("$.data.hourlyRate").value(260))
                .andExpect(jsonPath("$.data.bio").isNotEmpty()).andExpect(jsonPath("$.data.avgRating").value(4.9))
                .andExpect(jsonPath("$.data.status").value("ACTIVE")).andExpect(jsonPath("$.data.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("团课按场次批量核销，拒绝越权、取消场次和重复核销")
    void consumeSchedule() throws Exception {
        send(post(CONSUME, 1), coach2).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("无权核销其他教练的课程"));
        send(post(CONSUME, 1), member1).andExpect(status().isForbidden());
        send(post(CONSUME, 9999), admin).andExpect(status().isNotFound());
        send(delete(SCHEDULES + "/4"), staff).andExpect(status().isOk());
        send(post(CONSUME, 4), coach1).andExpect(status().isBadRequest());
        send(post(CONSUME, 1), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scheduleId").value(1))
                .andExpect(jsonPath("$.data.checkedInCount").value(2))
                .andExpect(jsonPath("$.data.schedule.status").value("FINISHED"))
                .andExpect(jsonPath("$.data.schedule.checkedInCount").value(2));
        assertThat(number("""
                SELECT COUNT(*) FROM course_booking WHERE schedule_id = 1 AND status = 'CHECKED_IN'
                AND checked_in_at IS NOT NULL AND checked_in_at = updated_at
                """)).isEqualTo(2);
        send(post(CONSUME, 1), coach1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该场次暂无待消课的预约记录"));
        send(get(COACH_HOME + "/today"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingConsumeCount").value(0));
        send(post(CONSUME, 2), staff).andExpect(status().isOk()).andExpect(jsonPath("$.data.checkedInCount").value(1));
        assertThat(text("SELECT status FROM course_booking WHERE id = 4")).isEqualTo("WAITLISTED");
    }

    @Test
    @DisplayName("空场可完课，已结束场次仅补签遗漏的正式预约")
    void consumeEmptyAndPartiallyCheckedSchedule() throws Exception {
        send(post(CONSUME, 4), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkedInCount").value(0))
                .andExpect(jsonPath("$.data.schedule.status").value("FINISHED"));
        send(post(BOOKINGS + "/1/checkin"), coach1).andExpect(status().isOk());
        jdbc.update("UPDATE course_schedule SET status = 'FINISHED' WHERE id = 1");
        send(get(COACH_HOME + "/today"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pendingReminders[*].pendingCount", contains(1)));
        send(post(CONSUME, 1), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkedInCount").value(1))
                .andExpect(jsonPath("$.data.schedule.checkedInCount").value(2));
    }

    @Test
    @DisplayName("私教核销兼容空请求体、空白和原样备注，超长或重复提交不扣次")
    void optionalTrainingRemark() throws Exception {
        String complete = TRAINING + "/2/complete";
        send(post(complete), coach2, Map.of("coachRemark", "长".repeat(1001))).andExpect(status().isBadRequest());
        send(post(complete), coach2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coachRemark").value("教练已完成授课消课"));
        send(post(complete), coach2).andExpect(status().isBadRequest());
        assertThat(number("SELECT remaining_times FROM member_card WHERE id = 4")).isEqualTo(6);
        LocalDate day = time.today().plusDays(8);
        for (String remark : List.of("", "   ", "  保留训练备注  ")) {
            long id = id(send(post(TRAINING), member2, training(2, day, "11:00", "12:00")));
            day = day.plusDays(1);
            send(post(TRAINING + "/{id}/confirm", id), coach2).andExpect(status().isOk());
            send(post(TRAINING + "/{id}/complete", id), coach2, Map.of("coachRemark", remark)).andExpect(status().isOk());
            assertThat(text("SELECT coach_remark FROM private_training_booking WHERE id = ?", id))
                    .isEqualTo(remark.isBlank() ? "教练已完成授课消课" : remark);
        }
        assertThat(number("SELECT remaining_times FROM member_card WHERE id = 4")).isEqualTo(3);
    }

    @Test
    @DisplayName("教练仅能读取名下档案，待确认私教取消后不再建立学员关系")
    void studentAccessFollowsBookings() throws Exception {
        String members = API + "/members";
        send(get(members + "/1"), coach1).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(1));
        send(get(members + "/2"), coach1).andExpect(status().isForbidden());
        send(get(STUDENTS + "/2"), coach1).andExpect(status().isForbidden());
        send(get(STUDENTS + "/2").param("coachId", "1"), admin).andExpect(status().isForbidden());
        send(get(STUDENTS), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].memberId", contains(1, 3)))
                .andExpect(jsonPath("$.data[*].remainingPrivateLessons", contains(0, 0)));
        long pending = id(send(post(TRAINING), member2, training(1, time.today().plusDays(7), "10:00", "11:00")));
        send(get(members + "/2"), coach1).andExpect(status().isOk());
        send(get(members + "/2/body-metrics"), coach1).andExpect(status().isForbidden());
        send(get(STUDENTS), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].memberId", contains(1, 2, 3)))
                .andExpect(jsonPath("$.data[1].completedLessonsCount").value(0));
        send(get(STUDENTS + "/2"), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cards", hasSize(3)))
                .andExpect(jsonPath("$.data.privateLessons[*].id", contains((int) pending)))
                .andExpect(jsonPath("$.data.groupBookings", hasSize(0)));
        send(post(TRAINING + "/{id}/cancel", pending), member2).andExpect(status().isOk());
        send(get(STUDENTS + "/2"), coach1).andExpect(status().isForbidden());
        send(get(members + "/2"), coach1).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("工作台汇总有效私教课包，学员详情按教练隔离并倒序返回预约、签到和授课")
    void studentCardsAndHistory() throws Exception {
        send(get(STUDENTS), coach2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].memberId", contains(1, 2)))
                .andExpect(jsonPath("$.data[1].memberNo").value("M20260002"))
                .andExpect(jsonPath("$.data[1].realName").value("王芳"))
                .andExpect(jsonPath("$.data[1].phone").value("13800138006"))
                .andExpect(jsonPath("$.data[1].gender").value("FEMALE"))
                .andExpect(jsonPath("$.data[1].levelName").value("金卡会员"))
                .andExpect(jsonPath("$.data[1].primaryCardNo").value("MC20260004"))
                .andExpect(jsonPath("$.data[1].primaryPlanName").value("私教八课包"))
                .andExpect(jsonPath("$.data[1].remainingPrivateLessons").value(7))
                .andExpect(jsonPath("$.data[1].completedLessonsCount").value(2));
        send(get(STUDENTS + "/2"), coach2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.member.id").value(2))
                .andExpect(jsonPath("$.data.cards[*].cardNo", contains("MC20260006", "MC20260004", "MC20260002")))
                .andExpect(jsonPath("$.data.cards[1].planName").value("私教八课包"))
                .andExpect(jsonPath("$.data.cards[1].cardType").value("PRIVATE_PACKAGE"))
                .andExpect(jsonPath("$.data.cards[1].endDate").isNotEmpty())
                .andExpect(jsonPath("$.data.cards[1].totalTimes").value(8))
                .andExpect(jsonPath("$.data.cards[1].remainingTimes").value(7))
                .andExpect(jsonPath("$.data.cards[1].status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.cards[2].balance").value(80.5))
                .andExpect(jsonPath("$.data.privateLessons[*].id", contains(2, 1)))
                .andExpect(jsonPath("$.data.privateLessons[*].status", contains("CONFIRMED", "COMPLETED")))
                .andExpect(jsonPath("$.data.groupBookings[*].id", contains(5, 3)))
                .andExpect(jsonPath("$.data.groupBookings[*].status", contains("CHECKED_IN", "BOOKED")));
        jdbc.update("""
                INSERT INTO member_card (card_no, member_id, plan_id, card_type, start_date, end_date,
                                         total_times, remaining_times, balance, status, created_at, updated_at)
                SELECT 'EXTRA', member_id, plan_id, card_type, start_date, end_date, total_times, 3, balance,
                       status, created_at, updated_at FROM member_card WHERE id = 4
                """);
        send(get(STUDENTS), coach2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[1].remainingPrivateLessons").value(10))
                .andExpect(jsonPath("$.data[1].completedLessonsCount").value(2));
        jdbc.update("UPDATE member_card SET status = 'FROZEN' WHERE card_no = 'EXTRA'");
        jdbc.update("UPDATE member_card SET end_date = ? WHERE id = 4", time.today().minusDays(1).toString());
        send(get(STUDENTS), coach2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[1].remainingPrivateLessons").value(0));
    }

    @Test
    @DisplayName("教练建档和更新在职状态，账号通过 BCrypt 登录")
    void coachDirectoryManagesProfiles() throws Exception {
        Map<String, Object> request = Map.of("specialty", "耐力训练", "hourlyRate", 168,
                "account", Map.of("username", "coach_new", "password", "123456", "realName", "王教练", "phone", "13908000001"));
        send(post(COACHES), staff, request).andExpect(status().isForbidden());
        JsonNode created = data(send(post(COACHES), admin, request));
        long id = created.path("id").asLong();
        assertThat(created.path("realName").asText()).isEqualTo("王教练");
        assertThat(text("SELECT password_hash FROM sys_user WHERE username = 'coach_new'")).startsWith("$2");
        send(get(WORKBENCH), login("coach_new")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coachId").value((int) id));
        send(put(COACHES + "/" + id), admin, Map.of("specialty", "训练恢复", "status", "INACTIVE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("INACTIVE"));
        send(get(COACHES), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id == " + id + ")]", hasSize(0)));
    }

    @Test
    @DisplayName("TC-CHK-01～02 次卡入场扣次、实时人数、重复签到与签退时长")
    void checkinChargesTimesAndTracksDuration() throws Exception {
        send(get(CHECKINS), staff).andExpect(status().isOk()).andExpect(jsonPath("$.data.activeInGymCount").value(1));
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 3)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该会员当前已在场馆内，请勿重复签到"));
        send(post(CHECKINS + "/3/out"), staff).andExpect(status().isOk());
        long before = number("SELECT remaining_times FROM member_card WHERE id = 3");
        JsonNode checkin = data(send(post(CHECKINS + "/in"), staff, Map.of("keyword", "13800138007", "cardId", 3)));
        long id = checkin.path("id").asLong();
        assertThat(checkin.path("activeInGymCount").asLong()).isEqualTo(1);
        assertThat(checkin.path("remainingTimes").asLong()).isEqualTo(before - 1);
        assertThat(number("SELECT remaining_times FROM member_card WHERE id = 3")).isEqualTo(before - 1);
        send(get(CHECKINS).param("memberId", "3"), member1).andExpect(status().isForbidden());
        send(get(CHECKINS).param("status", "IN_GYM").param("pageSize", "1"), member3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records", hasSize(1)))
                .andExpect(jsonPath("$.data.total").value(1));
        send(get(CHECKINS).param("memberId", "1"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeInGymCount").value(1));
        jdbc.update("UPDATE checkin_record SET check_in_time = ? WHERE id = ?",
                OffsetDateTime.parse(time.now()).minusMinutes(42).toString(), id);
        send(post(CHECKINS + "/" + id + "/out"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.durationMinutes").value(42))
                .andExpect(jsonPath("$.data.activeInGymCount").value(0));
        send(post(CHECKINS + "/" + id + "/out"), staff).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-CHK-03 拦截冻结、过期和不属于该会员的卡以及停用档案")
    void checkinRejectsUnavailableCards() throws Exception {
        jdbc.update("UPDATE member_card SET status = 'FROZEN' WHERE id = 1");
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("暂无有效可用会员卡（已冻结/已过期/余次不足）"));
        jdbc.update("UPDATE member_card SET status = 'ACTIVE', end_date = ? WHERE id = 1",
                time.today().minusDays(1).toString());
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1, "cardId", 1)).andExpect(status().isBadRequest());
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1, "cardId", 6)).andExpect(status().isBadRequest());
        jdbc.update("UPDATE member_profile SET status = 'FROZEN' WHERE id = 1");
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("会员状态必须为正常"));
    }

    @Test
    @DisplayName("会员可空体或指定次卡自助入场，重复签到不再扣次，签退仅限本人")
    void memberChecksInAndOutWithTimesCard() throws Exception {
        send(post(CHECKINS + "/3/out"), member1).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("无权签退其他会员的入场记录"));
        send(post(CHECKINS + "/3/out"), member3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_OUT"))
                .andExpect(jsonPath("$.data.activeInGymCount").value(0));

        long before = number("SELECT remaining_times FROM member_card WHERE id = 3");
        long recordId = id(send(post(CHECKINS + "/in"), member3)
                .andExpect(jsonPath("$.data.memberId").value(3))
                .andExpect(jsonPath("$.data.operatorId").value(7))
                .andExpect(jsonPath("$.data.cardId").value(3))
                .andExpect(jsonPath("$.data.status").value("IN_GYM"))
                .andExpect(jsonPath("$.data.remainingTimes").value(before - 1))
                .andExpect(jsonPath("$.data.remark").value("会员自助签到")));
        send(post(CHECKINS + "/in"), member3).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("该会员当前已在场馆内，请勿重复签到"));
        assertThat(number("SELECT remaining_times FROM member_card WHERE id = 3")).isEqualTo(before - 1);

        send(post(CHECKINS + "/{id}/out", recordId), member3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CHECKED_OUT"));
        send(post(CHECKINS + "/in"), member3, Map.of("cardId", 3)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_GYM"))
                .andExpect(jsonPath("$.data.remainingTimes").value(before - 2));
    }

    @Test
    @DisplayName("会员签到独立校验档案编号和关键词，不可借用他人卡")
    void selfCheckinRequiresMatchingIdentityAndCard() throws Exception {
        send(post(CHECKINS + "/in"), member1, Map.of("memberId", 2)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("会员仅可为本人办理入场签到"));
        send(post(CHECKINS + "/in"), member1, Map.of("keyword", "M20260002")).andExpect(status().isForbidden());
        send(post(CHECKINS + "/in"), member1, Map.of("memberId", 1, "keyword", "13800138006"))
                .andExpect(status().isForbidden());
        send(post(CHECKINS + "/in"), member1, Map.of("keyword", "unknown")).andExpect(status().isForbidden());
        send(post(CHECKINS + "/in"), member1, Map.of("cardId", 3)).andExpect(status().isBadRequest());
        send(post(CHECKINS + "/in"), member1, Map.of("memberId", 1, "keyword", " 13800138005 ", "remark", "晨练"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.remark").value("晨练"))
                .andExpect(jsonPath("$.data.activeInGymCount").value(2));
    }

    @Test
    @DisplayName("自助入场拒绝过期、冻结、余次为零的卡和冻结会员")
    void selfCheckinRejectsUnavailableCardsAndInactiveMember() throws Exception {
        send(post(CHECKINS + "/3/out"), member3).andExpect(status().isOk());
        jdbc.update("UPDATE member_card SET end_date = ? WHERE id = 3", time.today().minusDays(1).toString());
        send(post(CHECKINS + "/in"), member3).andExpect(status().isBadRequest());
        jdbc.update("UPDATE member_card SET end_date = NULL, status = 'FROZEN' WHERE id = 3");
        send(post(CHECKINS + "/in"), member3).andExpect(status().isBadRequest());
        jdbc.update("UPDATE member_card SET status = 'ACTIVE', remaining_times = 0 WHERE id = 3");
        send(post(CHECKINS + "/in"), member3).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("暂无有效可用会员卡（已冻结/已过期/余次不足）"));
        jdbc.update("UPDATE member_profile SET status = 'FROZEN' WHERE id = 1");
        send(post(CHECKINS + "/in"), member1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("会员状态必须为正常"));
        assertThat(number("SELECT COUNT(*) FROM checkin_record WHERE check_out_time IS NULL")).isZero();
    }

    @Test
    @DisplayName("无档案会员不能自助签到，前台仍须指定会员，教练无签到签退权限")
    void checkinRequiresMemberProfileOrFrontDeskIdentification() throws Exception {
        jdbc.update("UPDATE member_profile SET user_id = 1 WHERE id = 1");
        send(post(CHECKINS + "/in"), member1).andExpect(status().isForbidden());
        send(post(CHECKINS + "/in"), staff).andExpect(status().isBadRequest());
        send(post(CHECKINS + "/in"), coach1, Map.of("memberId", 2)).andExpect(status().isForbidden());
        send(post(CHECKINS + "/3/out"), coach1).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("会员持卡列表按套餐 ID 展示名称，已下架套餐仍可识别")
    void memberCardsIncludePlanNames() throws Exception {
        jdbc.update("UPDATE card_plan SET status = 'OFF_SALE' WHERE id = 2");
        send(get(API + "/member-cards"), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.planId == 2)].planName", contains("畅练月卡")))
                .andExpect(jsonPath("$.data[?(@.planId == 3)].planName", contains("进阶季卡")));
        send(get(API + "/member-cards"), member2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.planId == 6)].planName", contains("私教八课包")));
        send(get(API + "/member-cards"), member3).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].planName").value("十次健身卡"))
                .andExpect(jsonPath("$.data[0].remainingTimes").value(3));
    }

    @Test
    @DisplayName("TC-FIN-01 余额和积分边界失败时整笔消费回滚")
    void insufficientBalanceAndPointsRollback() throws Exception {
        jdbc.update("UPDATE member_card SET balance = 50 WHERE id = 2");
        long rows = number("SELECT COUNT(*) FROM finance_transaction");
        send(post(TRANSACTIONS + "/consume"), staff, storedSale("120.00", "器材租借"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("储值卡余额不足"));
        jdbc.update("UPDATE member_profile SET points = ? WHERE id = 2", Integer.MAX_VALUE);
        send(post(TRANSACTIONS + "/consume"), staff, storedSale("1.01", "饮料"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("会员积分超出允许范围"));
        assertThat(money("SELECT balance FROM member_card WHERE id = 2")).isEqualByComparingTo("50.00");
        assertThat(number("SELECT COUNT(*) FROM finance_transaction")).isEqualTo(rows);
    }

    @Test
    @DisplayName("TC-FIN-02 ADMIN 退款原路回冲，重复、非管理员和退款单退款均被拦截")
    void refundsRestoreStoredBalanceAndAudit() throws Exception {
        BigDecimal before = money("SELECT balance FROM member_card WHERE id = 2");
        long points = number("SELECT points FROM member_profile WHERE id = 2");
        JsonNode sale = data(send(post(TRANSACTIONS + "/consume"), staff, storedSale("10.23", "运动补给")));
        long id = sale.path("id").asLong();
        String refund = TRANSACTIONS + "/" + id + "/refund";
        assertThat(sale.path("txType").asText()).isEqualTo("STORED_CONSUME");
        assertThat(money("SELECT balance FROM member_card WHERE id = 2")).isEqualByComparingTo(before.subtract(new BigDecimal("10.23")));
        assertThat(number("SELECT points FROM member_profile WHERE id = 2")).isEqualTo(points + 10);
        send(post(refund), staff).andExpect(status().isForbidden());
        send(post(refund), member2).andExpect(status().isForbidden());
        JsonNode result = data(send(post(refund), admin, Map.of("reason", "取消用品购买")));
        assertThat(result.path("txType").asText()).isEqualTo("REFUND");
        assertThat(result.path("refTxId").asLong()).isEqualTo(id);
        assertThat(money("SELECT balance FROM member_card WHERE id = 2")).isEqualByComparingTo(before);
        assertThat(text("SELECT status FROM finance_transaction WHERE id = ?", id)).isEqualTo("REFUNDED");
        send(post(refund), admin).andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("该订单已退款"));
        send(post(TRANSACTIONS + "/" + result.path("id").asLong() + "/refund"), admin).andExpect(status().isBadRequest());
        assertThat(number("SELECT COUNT(*) FROM finance_transaction WHERE ref_tx_id = ?", id)).isEqualTo(1);
        send(get(TRANSACTIONS).param("txType", "REFUND").param("startDate", time.today().toString())
                .param("endDate", time.today().toString()), member2).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records", hasSize(1)));
        send(get(TRANSACTIONS).param("memberId", "2"), member1).andExpect(status().isForbidden());
        send(get(SYSTEM + "/audit-logs").param("action", "REFUND"), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].module").value("FINANCE"));
    }

    @Test
    @DisplayName("已发布公告置顶优先，草稿仅运营可见")
    void announcementPublicationAndPinning() throws Exception {
        long id = id(send(post(ANNOUNCEMENTS), staff, Map.of("title", "置顶测试", "content", "更新课程时间",
                "status", "DRAFT", "pinned", true)));
        send(get(ANNOUNCEMENTS).param("status", "DRAFT"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.id == " + id + ")]", hasSize(1)));
        send(get(ANNOUNCEMENTS), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.id == " + id + ")]", hasSize(0)));
        send(put(ANNOUNCEMENTS + "/" + id), staff, Map.of("title", "置顶测试", "content", "更新课程时间",
                "status", "PUBLISHED", "pinned", true)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());
        send(get(ANNOUNCEMENTS), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].title").value("置顶测试"));
        send(delete(ANNOUNCEMENTS + "/" + id), member1).andExpect(status().isForbidden());
        send(delete(ANNOUNCEMENTS + "/" + id), staff).andExpect(status().isOk());
        assertThat(number("SELECT COUNT(*) FROM announcement WHERE id = ?", id)).isZero();
    }

    @Test
    @DisplayName("会员反馈待处理、回复、关闭及站内提醒归属和已读数")
    void feedbackAndNotificationsAreScoped() throws Exception {
        long id = id(send(post(FEEDBACK), member1, Map.of("category", "建议", "title", "开放时段", "content", "建议提前开放")));
        String reply = FEEDBACK + "/" + id + "/reply";
        send(post(reply), staff, Map.of("status", "CLOSED")).andExpect(status().isBadRequest());
        send(post(reply), member1, Map.of("replyContent", "自助回复")).andExpect(status().isForbidden());
        send(get(FEEDBACK).param("memberId", "1"), member2).andExpect(status().isForbidden());
        send(post(reply), staff, Map.of("replyContent", "已记录开馆建议")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REPLIED"));
        send(post(reply), staff, Map.of("status", "CLOSED")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.replyContent").value("已记录开馆建议"));
        JsonNode inbox = data(send(get(NOTIFICATIONS).param("unreadOnly", "true"), member1));
        long unread = inbox.path("unreadCount").asLong();
        long notice = number("SELECT id FROM sys_notification WHERE user_id = 5 AND biz_type = 'FEEDBACK_REPLY'");
        assertThat(unread).isGreaterThan(0);
        assertThat(data(send(get(NOTIFICATIONS), member1)).path("unreadCount").asLong()).isEqualTo(unread);
        send(patch(NOTIFICATIONS + "/" + notice + "/read"), member2).andExpect(status().isForbidden());
        send(patch(NOTIFICATIONS + "/" + notice + "/read"), member1).andExpect(status().isOk());
        assertThat(data(send(get(NOTIFICATIONS), member1)).path("unreadCount").asLong()).isEqualTo(unread - 1);
        send(patch(NOTIFICATIONS + "/read-all"), member1).andExpect(status().isOk());
        send(get(NOTIFICATIONS).param("unreadOnly", "true"), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0)).andExpect(jsonPath("$.data.records", hasSize(0)));
        assertThat(number("SELECT COUNT(*) FROM sys_notification WHERE user_id = 6 AND is_read = 0")).isPositive();
    }

    @Test
    @DisplayName("系统账号只由 ADMIN 启停且停用立即阻断现有令牌")
    void accountStatusAndAccessControl() throws Exception {
        String users = SYSTEM + "/users";
        send(get(users), staff).andExpect(status().isForbidden());
        send(get(users).param("role", "COACH").param("pageSize", "1"), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.records", hasSize(1)))
                .andExpect(jsonPath("$.data.records[0].passwordHash").doesNotExist());
        send(patch(users), admin, Map.of("userId", 4, "status", "DISABLED")).andExpect(status().isOk());
        send(get(AUTH + "/me"), coach2).andExpect(status().isUnauthorized());
        send(post(AUTH + "/login"), null, Map.of("username", "coach2", "password", "123456"))
                .andExpect(status().isUnauthorized());
        send(patch(users + "/4"), admin, Map.of("status", "ACTIVE")).andExpect(status().isOk());
        send(get(AUTH + "/me"), login("coach2")).andExpect(status().isOk());
        send(patch(users + "/1"), admin, Map.of("status", "DISABLED")).andExpect(status().isBadRequest());
        send(get(SYSTEM + "/audit-logs").param("action", "USER_STATUS"), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2));
    }

    @Test
    @DisplayName("TC-SYS-01 经营看板、净营收与可筛选的 UTF-8 BOM CSV")
    void dashboardAndCsvExports() throws Exception {
        jdbc.update("UPDATE course_schedule SET schedule_date = ? WHERE id = 3", time.today().toString());
        jdbc.update("UPDATE private_training_booking SET training_date = ? WHERE id = 1", time.today().toString());
        JsonNode before = data(send(get(DASHBOARD), staff));
        BigDecimal previous = before.path("kpi").path("revenueThisMonth").decimalValue();
        String description = "器材,\"饮料\"\n备注";
        long sale = id(send(post(TRANSACTIONS + "/consume"), staff,
                Map.of("memberId", 3, "paymentMethod", "CASH", "amount", "12.34", "itemDesc", description)));
        send(get(DASHBOARD), member1).andExpect(status().isForbidden());
        JsonNode overview = data(send(get(DASHBOARD), staff)
                .andExpect(jsonPath("$.data.kpi.totalMembers").value(3))
                .andExpect(jsonPath("$.data.kpi.activeInGymCount").value(1))
                .andExpect(jsonPath("$.data.revenueTrend.labels", hasSize(6)))
                .andExpect(jsonPath("$.data.newMemberTrend.data", hasSize(6)))
                .andExpect(jsonPath("$.data.dailyRevenueTrend.labels", hasSize(30)))
                .andExpect(jsonPath("$.data.dailyNewMemberTrend.data", hasSize(30)))
                .andExpect(jsonPath("$.data.cardTypeDistribution", hasSize(6)))
                .andExpect(jsonPath("$.data.popularCourses").isArray())
                .andExpect(jsonPath("$.data.coachRanking[0].name").value("苏婉"))
                .andExpect(jsonPath("$.data.coachRanking[0].completedLessons").value(2))
                .andExpect(jsonPath("$.data.coachRanking[0].value").value(1.83)));
        assertThat(overview.path("kpi").path("revenueThisMonth").decimalValue())
                .isEqualByComparingTo(previous.add(new BigDecimal("12.34")));
        assertThat(overview.path("revenueTrend").path("data").get(5).decimalValue())
                .isEqualByComparingTo(previous.add(new BigDecimal("12.34")));
        String csv = csv(send(get(EXPORTS + "/transactions.csv").param("memberId", "3")
                .param("startDate", time.today().toString()).param("paymentMethod", "CASH"), staff));
        assertThat(csv.split("\r\n")[0].split(",")).hasSize(11);
        assertThat(csv).contains("\"器材,\"\"饮料\"\"\n备注\"").doesNotContain("DEMO-TX-002");
        String members = csv(send(get(EXPORTS + "/members.csv").param("memberNo", "M20260002"), admin));
        assertThat(members.split("\r\n")[0].split(",")).hasSize(8);
        assertThat(members).contains("M20260002", "王芳").doesNotContain("M20260001");
        send(post(TRANSACTIONS + "/" + sale + "/refund"), admin).andExpect(status().isOk());
        assertThat(data(send(get(DASHBOARD), staff)).path("kpi").path("revenueThisMonth").decimalValue())
                .isEqualByComparingTo(previous);
    }

    @Test
    @Transactional
    @DisplayName("老库补建门店表，按开关补数且重复启动保留原业务记录和设备状态")
    void upgradesStoreTablesWithoutReplayingCoreSeeds(@Autowired PlatformTransactionManager transactions) throws Exception {
        jdbc.update("UPDATE member_profile SET points = 777 WHERE id = 1");
        var before = CORE_TABLES.stream().map(table -> jdbc.queryForList("SELECT * FROM " + table + " ORDER BY id"))
                .toList();
        jdbc.execute("DROP TABLE gym_equipment");
        jdbc.execute("DROP TABLE gym_store");
        var args = new DefaultApplicationArguments();
        new SqliteConfig().databaseInitializer(jdbc.getDataSource(), jdbc, transactions, false).run(args);
        assertThat(number("SELECT COUNT(*) FROM gym_store")).isZero();
        assertThat(number("SELECT COUNT(*) FROM gym_equipment")).isZero();

        initializer.run(args);
        assertThat(number("SELECT COUNT(*) FROM gym_store WHERE status = 'OPEN'")).isEqualTo(2);
        assertThat(number("SELECT COUNT(*) FROM gym_equipment")).isEqualTo(12);
        assertThat(jdbc.queryForList("SELECT name FROM pragma_index_info('idx_gym_equipment_store_status') ORDER BY seqno",
                String.class)).containsExactly("store_id", "status");
        jdbc.update("UPDATE gym_equipment SET status = 'MAINTENANCE' WHERE id = 1");
        initializer.run(args);
        assertThat(text("SELECT status FROM gym_equipment WHERE id = 1")).isEqualTo("MAINTENANCE");
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
        for (int i = 0; i < CORE_TABLES.size(); i++) {
            String table = CORE_TABLES.get(i);
            assertThat(jdbc.queryForList("SELECT * FROM " + table + " ORDER BY id"))
                    .as("升级前后 %s 数据", table).isEqualTo(before.get(i));
        }
    }

    @Test
    @DisplayName("四种角色可查看各门店实时汇总，签到人数仅计入主店")
    void storesSummarizeAttendanceAndEquipment() throws Exception {
        send(get(STORES), null).andExpect(status().isUnauthorized());
        send(get(EQUIPMENTS, 1), null).andExpect(status().isUnauthorized());
        for (String token : List.of(member1, coach1, staff, admin)) {
            JsonNode stores = data(send(get(STORES), token));
            assertThat(stores.size()).isEqualTo(2);
            JsonNode main = stores.get(0);
            assertThat(main.get("id").asLong()).isEqualTo(1);
            assertThat(main.get("storeName").asText()).isEqualTo("光谷核心旗舰店");
            assertThat(main.get("currentInGymCount").asLong()).isEqualTo(1);
            assertThat(main.get("availableEquipments").asLong()).isEqualTo(4);
            assertThat(main.get("inUseEquipments").asLong()).isEqualTo(1);
            assertThat(main.get("maintenanceEquipments").asLong()).isEqualTo(1);
            assertThat(main.get("occupancyRate").decimalValue()).isEqualByComparingTo("16.7");
            assertThat(stores.get(1).get("id").asLong()).isEqualTo(2);
            assertThat(stores.get(1).get("currentInGymCount").asLong()).isZero();
            assertThat(stores.get(1).get("availableEquipments").asLong()).isEqualTo(5);
            assertThat(stores.get(1).get("inUseEquipments").asLong()).isZero();
            assertThat(stores.get(1).get("maintenanceEquipments").asLong()).isEqualTo(1);
            assertThat(stores.get(1).get("occupancyRate").decimalValue()).isEqualByComparingTo("0.0");
            for (JsonNode store : stores) {
                assertThat(store.get("totalEquipments").asLong()).isEqualTo(6).isEqualTo(
                        store.get("availableEquipments").asLong() + store.get("inUseEquipments").asLong()
                                + store.get("maintenanceEquipments").asLong());
            }
            assertThat(data(send(get(EQUIPMENTS, 1), token)).get("store")).isEqualTo(main);
        }
        send(post(CHECKINS + "/3/out"), staff).andExpect(status().isOk());
        send(get(STORES), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].currentInGymCount").value(0))
                .andExpect(jsonPath("$.data[0].inUseEquipments").value(0));
        assertThat(text("SELECT status FROM gym_equipment WHERE id = 2")).isEqualTo("AVAILABLE");
    }

    @Test
    @DisplayName("分区和状态可单独或组合筛选，摘要始终统计全店，空门店占用率为零")
    void filtersEquipmentWithinStore() throws Exception {
        send(get(EQUIPMENTS, 1).param("zoneName", "有氧区"), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.equipments[*].id", contains(1, 2)));
        send(get(EQUIPMENTS, 1).param("status", "IN_USE"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.equipments[*].id", contains(2)));
        send(get(EQUIPMENTS, 1).param("zoneName", "有氧区").param("status", "AVAILABLE"), coach1)
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.store.totalEquipments").value(6))
                .andExpect(jsonPath("$.data.equipments", hasSize(1)))
                .andExpect(jsonPath("$.data.equipments[0].equipmentCode").value("GG-001"))
                .andExpect(jsonPath("$.data.equipments[0].storeId").value(1));
        send(get(EQUIPMENTS, 999), admin).andExpect(status().isNotFound());
        send(get(EQUIPMENTS, 2).param("status", "BROKEN"), member1).andExpect(status().isBadRequest());
        jdbc.update("DELETE FROM gym_equipment WHERE store_id = 2");
        send(get(EQUIPMENTS, 2), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.store.totalEquipments").value(0))
                .andExpect(jsonPath("$.data.store.occupancyRate").value(0.0))
                .andExpect(jsonPath("$.data.equipments", hasSize(0)));
    }

    @Test
    @DisplayName("前台和管理员切换设备状态，立即更新占用率并记录经办人")
    void equipmentUpdatesRefreshSummaryAndAudit() throws Exception {
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeInGymCount").value(2));
        String old = "2020-01-01T00:00:00+08:00";
        jdbc.update("UPDATE gym_equipment SET updated_at = ? WHERE id = 1", old);
        JsonNode item = data(send(patch(EQUIPMENT_STATUS, 1), staff, Map.of("status", "IN_USE", "remark", "正在使用")));
        assertThat(item.get("status").asText()).isEqualTo("IN_USE");
        assertThat(item.get("remark").asText()).isEqualTo("正在使用");
        assertThat(item.get("updatedAt").asText()).isNotEqualTo(old)
                .isEqualTo(text("SELECT updated_at FROM gym_equipment WHERE id = 1"));
        send(get(STORES), member1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].availableEquipments").value(3))
                .andExpect(jsonPath("$.data[0].inUseEquipments").value(2))
                .andExpect(jsonPath("$.data[0].occupancyRate").value(33.3));
        send(patch(EQUIPMENT_STATUS, 1), admin, Map.of("status", "AVAILABLE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"));
        send(get(STORES), coach1).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].inUseEquipments").value(1))
                .andExpect(jsonPath("$.data[0].occupancyRate").value(16.7));
        assertThat(jdbc.queryForList("""
                SELECT operator_id FROM audit_log WHERE module = 'STORE' AND action = 'EQUIPMENT_STATUS'
                ORDER BY id
                """, Long.class)).containsExactly(2L, 1L);
    }

    @Test
    @DisplayName("门店在场人数不足时拒绝新增占用，设备和审计均不变")
    void rejectsExcessEquipmentUsage() throws Exception {
        for (int id : List.of(5, 9)) {
            String query = "SELECT * FROM gym_equipment WHERE id = ?";
            var before = jdbc.queryForMap(query, id);
            assertThat(before.get("status")).isEqualTo("AVAILABLE");
            send(patch(EQUIPMENT_STATUS, id), staff, Map.of("status", "IN_USE", "remark", "正在使用"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("当前门店实时在场人数不足，使用中设备数不能超过实时在场人数"));
            assertThat(jdbc.queryForMap(query, id)).isEqualTo(before);
        }
        assertThat(number("SELECT COUNT(*) FROM audit_log WHERE module = 'STORE'")).isZero();
    }

    @Test
    @DisplayName("签退只释放超额的高编号设备，并同步更新时间")
    void checkoutReleasesHighestEquipmentIdFirst() throws Exception {
        send(patch(EQUIPMENT_STATUS, 2), staff, Map.of("status", "IN_USE")).andExpect(status().isOk());
        send(post(CHECKINS + "/in"), staff, Map.of("memberId", 1)).andExpect(status().isOk());
        send(patch(EQUIPMENT_STATUS, 5), staff, Map.of("status", "IN_USE")).andExpect(status().isOk());
        String old = "2020-01-01T00:00:00+08:00";
        jdbc.update("UPDATE gym_equipment SET updated_at = ? WHERE id = 5", old);
        send(post(CHECKINS + "/3/out"), staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.activeInGymCount").value(1));
        assertThat(text("SELECT status FROM gym_equipment WHERE id = 2")).isEqualTo("IN_USE");
        assertThat(text("SELECT status FROM gym_equipment WHERE id = 5")).isEqualTo("AVAILABLE");
        assertThat(text("SELECT updated_at FROM gym_equipment WHERE id = 5")).isNotEqualTo(old);
    }

    @Test
    @DisplayName("拒绝设备越权、非法状态、过长备注及不存在的设备，不产生变更或审计")
    void rejectsInvalidEquipmentUpdates() throws Exception {
        var request = Map.of("status", "MAINTENANCE");
        send(patch(EQUIPMENT_STATUS, 1), null, request).andExpect(status().isUnauthorized());
        send(patch(EQUIPMENT_STATUS, 1), member1, request).andExpect(status().isForbidden());
        send(patch(EQUIPMENT_STATUS, 1), coach1, request).andExpect(status().isForbidden());
        send(patch(EQUIPMENT_STATUS, 999), staff, request).andExpect(status().isNotFound());
        send(patch(EQUIPMENT_STATUS, 1), admin, Map.of()).andExpect(status().isBadRequest());
        send(patch(EQUIPMENT_STATUS, 1), staff, json.createObjectNode().putNull("status"))
                .andExpect(status().isBadRequest());
        send(patch(EQUIPMENT_STATUS, 1), admin, Map.of("status", "UNKNOWN")).andExpect(status().isBadRequest());
        send(patch(EQUIPMENT_STATUS, 1), staff, Map.of("status", "IN_USE", "remark", "长".repeat(201)))
                .andExpect(status().isBadRequest());
        assertThat(text("SELECT status FROM gym_equipment WHERE id = 1")).isEqualTo("AVAILABLE");
        assertThat(number("SELECT COUNT(*) FROM audit_log WHERE module = 'STORE'")).isZero();
    }

    @Test
    @DisplayName("TC-SYS-02 导出 SQL 实际回放新库，核对每张表、索引、外键及序列")
    void sqlBackupRestoresAllTablesAndData(@TempDir Path restoreDirectory) throws Exception {
        send(get(BACKUP), null).andExpect(status().isUnauthorized());
        send(get(BACKUP), member1).andExpect(status().isForbidden());
        send(get(BACKUP), staff).andExpect(status().isForbidden());

        long note = id(send(post(ANNOUNCEMENTS), staff, Map.of("title", "备份 '标题'; --", "content", "第一行\r\n'o''k';\n最后一行")));
        jdbc.update("UPDATE announcement SET content = CAST(X'410042E4B8AD' AS TEXT) WHERE id = 1");
        jdbc.update("UPDATE announcement SET content = X'0001FEFF' WHERE id = 2");
        jdbc.update("UPDATE sqlite_sequence SET seq = 1000 WHERE name = 'announcement'");
        MockHttpServletResponse response = send(get(BACKUP), admin)
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("fitness_center_backup_")))
                .andReturn().getResponse();
        Path script = restoreDirectory.resolve("export.sql");
        Files.write(script, response.getContentAsByteArray());
        String sql = Files.readString(script, StandardCharsets.UTF_8);
        assertThat(sql).startsWith("PRAGMA foreign_keys = OFF;\nBEGIN TRANSACTION;")
                .contains("CREATE TABLE gym_store", "CREATE TABLE gym_equipment",
                        "INSERT INTO \"gym_store\"", "INSERT INTO \"gym_equipment\"")
                .contains("CREATE TABLE", "CREATE UNIQUE INDEX", "INSERT INTO", "BACKUP_EXPORT", "CAST(X'410042E4B8AD' AS TEXT)")
                .endsWith("COMMIT;\nPRAGMA foreign_keys = ON;\n");

        Path blank = restoreDirectory.resolve("restored.db");
        assertThat(blank).doesNotExist();
        try (Connection restored = DriverManager.getConnection("jdbc:sqlite:" + blank);
             Statement statement = restored.createStatement()) {
            // SQLite JDBC 的 executeLargeUpdate 交由 SQLite 执行整个脚本，包括文本中的分号和换行。
            statement.executeLargeUpdate(sql);
            JdbcTemplate replay = new JdbcTemplate(new SingleConnectionDataSource(restored, true));
            for (String table : TABLES) {
                assertThat(scalar(statement, "SELECT COUNT(*) FROM " + table))
                        .as("还原 %s 行数", table).isEqualTo(Long.toString(number("SELECT COUNT(*) FROM " + table)));
                String readRows = "SELECT * FROM " + table + " ORDER BY id";
                assertThat(replay.queryForList(readRows)).as("还原 %s 数据", table)
                        .usingRecursiveComparison().isEqualTo(jdbc.queryForList(readRows));
            }
            assertThat(scalar(statement, "SELECT content FROM announcement WHERE id = " + note))
                    .isEqualTo(text("SELECT content FROM announcement WHERE id = ?", note));
            assertThat(scalar(statement, "SELECT title FROM announcement WHERE id = " + note)).isEqualTo("备份 '标题'; --");
            assertThat(scalar(statement, "SELECT typeof(content)||':'||hex(content) FROM announcement WHERE id = 1"))
                    .isEqualTo("text:410042E4B8AD");
            assertThat(scalar(statement, "SELECT typeof(content)||':'||hex(content) FROM announcement WHERE id = 2"))
                    .isEqualTo("blob:0001FEFF");
            String schema = """
                    SELECT type, name, sql FROM sqlite_schema
                    WHERE substr(name, 1, 7) <> 'sqlite_' AND sql IS NOT NULL
                    ORDER BY type, name
                    """;
            assertThat(replay.queryForList(schema)).containsExactlyElementsOf(jdbc.queryForList(schema));
            assertThat(scalar(statement, "SELECT seq FROM sqlite_sequence WHERE name = 'announcement'")).isEqualTo("1000");
            assertThat(scalar(statement, "PRAGMA foreign_keys")).isEqualTo("1");
            try (ResultSet errors = statement.executeQuery("PRAGMA foreign_key_check")) {
                assertThat(errors.next()).isFalse();
            }
            assertThat(scalar(statement, "PRAGMA integrity_check")).isEqualTo("ok");
            assertThat(scalar(statement, "SELECT COUNT(*) FROM audit_log WHERE action = 'BACKUP_EXPORT'")).isEqualTo("1");
        }
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mvc.perform(request);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body)), token);
    }

    private JsonNode data(ResultActions result) throws Exception {
        byte[] response = result.andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(response).path("data");
    }

    private long id(ResultActions result) throws Exception {
        return data(result).path("id").asLong();
    }

    private String login(String username) throws Exception {
        return login(mvc, json, username);
    }

    private static String login(MockMvc mvc, ObjectMapper json, String username) throws Exception {
        var response = mvc.perform(post(AUTH + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("username", username, "password", "123456"))))
                .andExpect(status().isOk()).andReturn().getResponse();
        return json.readTree(response.getContentAsByteArray()).path("data").path("token").asText();
    }

    private long createSlot(long coachId, String room, LocalDate date, int capacity) throws Exception {
        return id(send(post(SCHEDULES), staff, slot(1, coachId, room, date, "09:00", "10:00", capacity)));
    }

    private Map<String, Object> slot(long courseId, long coachId, String room, LocalDate date,
                                     String start, String end, int capacity) {
        return Map.of("courseId", courseId, "coachId", coachId, "roomName", room, "scheduleDate", date,
                "startTime", start, "endTime", end, "maxCapacity", capacity);
    }

    private ResultActions book(long scheduleId, String token, boolean allowWaitlist) throws Exception {
        return send(post(BOOKINGS), token, Map.of("scheduleId", scheduleId, "allowWaitlist", allowWaitlist));
    }

    private Map<String, Object> training(long coachId, LocalDate date, String start, String end) {
        return Map.of("coachId", coachId, "trainingDate", date, "startTime", start, "endTime", end, "trainingGoal", "增强核心稳定性");
    }

    private Map<String, Object> storedSale(String amount, String description) {
        return Map.of("memberId", 2, "cardId", 2, "paymentMethod", "CARD_BALANCE", "amount", amount, "itemDesc", description);
    }

    private String csv(ResultActions result) throws Exception {
        byte[] bytes = result.andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("text/csv")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString(".csv")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(bytes).startsWith((byte) 0xef, (byte) 0xbb, (byte) 0xbf);
        return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
    }

    private long number(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private BigDecimal money(String sql) {
        return jdbc.queryForObject(sql, BigDecimal.class);
    }

    private String text(String sql, Object... args) {
        return jdbc.queryForObject(sql, String.class, args);
    }

    private String scalar(Statement statement, String sql) throws Exception {
        try (ResultSet rows = statement.executeQuery(sql)) {
            assertThat(rows.next()).isTrue();
            return rows.getString(1);
        }
    }
}
