package com.fitness;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.common.BusinessTime;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 通过真实 HTTP 请求映射、事务和独立 SQLite 文件验收 TASK-001。 */
@SpringBootTest
@AutoConfigureMockMvc
class CoreBackendIntegrationTest {
    private static final String API = "/api/v1";
    private static final String AUTH = API + "/auth";
    private static final String SMS_LOGIN = AUTH + "/sms-login";
    private static final String MEMBERS = API + "/members";
    private static final String PLANS = API + "/card-plans";
    private static final String CARDS = API + "/member-cards";
    private static final String DEMO_PASSWORD = "123456";
    private static final String TEST_KEY = "fitness-test-only-signing-key-longer-than-32-bytes";

    @TempDir
    static Path testDirectory;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("fitness.sqlite.path", () -> testDirectory.resolve("sqlite/core-tests.db").toString());
        registry.add("fitness.jwt.secret", () -> TEST_KEY);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired BusinessTime time;
    @Autowired BCryptPasswordEncoder encoder;
    @Autowired @Qualifier("databaseInitializer") ApplicationRunner initializer;

    @ParameterizedTest(name = "TC-AUTH-01 {0} 登录为 {1}")
    @CsvSource({"admin,ADMIN", "staff,STAFF", "coach1,COACH", "coach2,COACH",
            "member1,MEMBER", "member2,MEMBER", "member3,MEMBER", "13800138002,STAFF"})
    void demoLoginValidatesBcryptAndIssuesJwt(String account, String role) throws Exception {
        JsonNode data = ok(send(post(AUTH + "/login"), null, Map.of("account", account, "password", DEMO_PASSWORD)));
        assertThat(data.path("user").path("role").asText()).isEqualTo(role);
        String token = data.path("token").asText();
        assertThat(token.split("\\.")).hasSize(3);
        mvc.perform(authorized(get(AUTH + "/me"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value(role))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "http://localhost:9000", "http://127.0.0.1:4321"})
    void localH5PreflightAllowsBearerHeadersWithoutCredentials(String origin) throws Exception {
        mvc.perform(options(SMS_LOGIN).header(HttpHeaders.ORIGIN, origin)
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, origin))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "Authorization, Content-Type"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void rejectsNonLocalH5Preflight() throws Exception {
        mvc.perform(options(SMS_LOGIN).header(HttpHeaders.ORIGIN, "http://localhost.example.org:9000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @ParameterizedTest
    @CsvSource({"phone,123456", "mobile,4321", "account,1234567890"})
    @Transactional
    void smsLoginIssuesMemberJwtAndRecordsAudit(String field, String code) throws Exception {
        JsonNode data = ok(send(post(SMS_LOGIN), null, Map.of(field, "13800138005", "code", code)));
        assertThat(data.path("user").path("role").asText()).isEqualTo("MEMBER");
        assertThat(data.path("user").path("username").asText()).isEqualTo("member1");
        JsonNode me = ok(mvc.perform(authorized(get(AUTH + "/me"), data.path("token").asText())));
        assertThat(me).isEqualTo(data.path("user"));
        assertAuthAudit("SMS_LOGIN", me.path("id").asLong());
    }

    @Test
    @Transactional
    void smsLoginRejectsUnknownOrDisabledMember() throws Exception {
        send(post(SMS_LOGIN), null, Map.of("phone", "13900000999", "code", "123456"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("手机号未注册或账号不存在"));
        jdbc.update("UPDATE sys_user SET status = 'DISABLED' WHERE phone = '13800138005'");
        send(post(SMS_LOGIN), null, Map.of("phone", "13800138005", "code", "123456"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("账号已停用"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"13800138001", "13800138002", "13800138003"})
    void smsLoginRejectsNonMembers(String phone) throws Exception {
        send(post(SMS_LOGIN), null, Map.of("phone", phone, "code", "123456"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("该账号请使用账号密码登录"))
                .andExpect(jsonPath("$.data.token").doesNotExist());
    }

    @Test
    void smsLoginValidatesPhoneAndPlaceholderCode() throws Exception {
        for (var body : List.of(Map.of("phone", "13800138005"), Map.of("code", "123456"),
                Map.of("phone", "1380013800X", "code", "123456"), Map.of("phone", "13800138005", "code", "    "),
                Map.of("phone", "13800138005", "code", "123"), Map.of("phone", "13800138005", "code", "12345678901"))) {
            send(post(SMS_LOGIN), null, body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    @Nested
    @TestPropertySource(properties = "fitness.auth.demo-sms-login-enabled=false")
    class DemoSmsDisabled {
        @Test
        void rejectsEvenActiveMembers(@Autowired MockMvc disabledMvc) throws Exception {
            disabledMvc.perform(post(SMS_LOGIN).contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsBytes(Map.of("phone", "13800138005", "code", "123456"))))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("当前环境未开启演示验证码登录"));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "staff", "coach1", "member1"})
    @Transactional
    void logoutRecordsAuthenticatedOperator(String account) throws Exception {
        String token = login(account);
        mvc.perform(authorized(post(AUTH + "/logout"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200)).andExpect(jsonPath("$.data").isEmpty());
        assertAuthAudit("LOGOUT", jdbc.queryForObject("SELECT id FROM sys_user WHERE username = ?", Long.class, account));
    }

    @Test
    void logoutRequiresBearerToken() throws Exception {
        mvc.perform(post(AUTH + "/logout")).andExpect(status().isUnauthorized());
    }

    private void assertAuthAudit(String action, long operatorId) {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM audit_log WHERE module = 'AUTH' AND action = ? AND operator_id = ?
                """, Integer.class, action, operatorId)).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-AUTH-02 拒绝错误密码、未知账号与停用账号")
    void invalidCredentialsOrDisabledUser() throws Exception {
        for (String account : List.of("admin", "no-such-account")) {
            send(post(AUTH + "/login"), null, Map.of("username", account, "password", "bad-password"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("用户名或密码错误"))
                    .andExpect(jsonPath("$.data.token").doesNotExist());
        }
        JsonNode registered = register("disabled_user", "13900000101");
        String token = login("disabled_user");
        jdbc.update("UPDATE sys_user SET status = 'DISABLED' WHERE id = ?", registered.path("id").asLong());
        send(post(AUTH + "/login"), null, Map.of("phone", "13900000101", "password", DEMO_PASSWORD))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("账号已停用"));
        mvc.perform(authorized(get(AUTH + "/me"), token)).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("TC-AUTH-03 注册强制 MEMBER，并分别校验用户名与手机号唯一性")
    void registrationCreatesMemberAndRejectsDuplicates() throws Exception {
        JsonNode registered = ok(send(post(AUTH + "/register"), null, Map.of(
                "username", "self_registered", "password", DEMO_PASSWORD, "realName", "自助会员",
                "phone", "13900000102", "role", "ADMIN")));
        assertThat(registered.path("role").asText()).isEqualTo("MEMBER");
        assertThat(registered.path("memberNo").asText()).startsWith("M");
        assertThat(jdbc.queryForObject("SELECT user_id FROM member_profile WHERE id = ?", Long.class,
                registered.path("memberId").asLong())).isEqualTo(registered.path("id").asLong());
        String storedHash = jdbc.queryForObject("SELECT password_hash FROM sys_user WHERE id = ?",
                String.class, registered.path("id").asLong());
        assertThat(storedHash).startsWith("$2").isNotEqualTo(DEMO_PASSWORD);
        assertThat(encoder.matches(DEMO_PASSWORD, storedHash)).isTrue();
        send(post(AUTH + "/register"), null, registration("another_user", "13900000102"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("手机号已被注册"));
        send(post(AUTH + "/register"), null, registration("self_registered", "13900000103"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("用户名已被注册"));
    }

    @Test
    @DisplayName("TC-AUTH-04 在无令牌、坏签名和过期令牌时返回统一的 401")
    void missingInvalidOrExpiredJwtReturns401() throws Exception {
        mvc.perform(get(MEMBERS)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401)).andExpect(jsonPath("$.timestamp").isNotEmpty());
        String valid = login("admin");
        String invalid = valid.substring(0, valid.lastIndexOf('.') + 1) + "invalid-signature";
        String expired = Jwts.builder().issuer("fitness-center").subject("1")
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(TEST_KEY.getBytes(StandardCharsets.UTF_8))).compact();
        for (String token : List.of(invalid, expired)) {
            mvc.perform(authorized(get(MEMBERS), token)).andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }
    }

    @Test
    @DisplayName("TC-AUTH-05 对前台、教练和会员拦截超出角色的写操作")
    void rbacRejectsForbiddenOperations() throws Exception {
        String member = login("member1");
        send(post(CARDS + "/open"), member, openRequest(1, 2)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));
        mvc.perform(authorized(get(MEMBERS), member)).andExpect(status().isForbidden());
        send(post(PLANS), login("staff"), monthlyPlan("STAFF-NOT-ALLOWED", "月卡")).andExpect(status().isForbidden());
        send(post(MEMBERS), login("coach1"), registration("coach_denied", "13900000104"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-AUTH-06 会员仅可查本人档案、体测、会员卡及预警")
    void memberCannotViewAnotherMember() throws Exception {
        String member = login("member1");
        mvc.perform(authorized(get(MEMBERS + "/1"), member)).andExpect(status().isOk());
        mvc.perform(authorized(get(MEMBERS + "/1/body-metrics"), member)).andExpect(status().isOk());
        for (String path : List.of(MEMBERS + "/2", MEMBERS + "/2/body-metrics", MEMBERS + "/999999")) {
            mvc.perform(authorized(get(path), member)).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));
        }
        for (String path : List.of(CARDS, CARDS + "/alerts")) {
            mvc.perform(authorized(get(path).param("memberId", "2"), member)).andExpect(status().isForbidden());
            JsonNode own = ok(mvc.perform(authorized(get(path), member)));
            assertThat(own).isNotEmpty();
            own.forEach(card -> assertThat(card.path("memberId").asLong()).isEqualTo(1L));
        }
        send(post(MEMBERS + "/1/body-metrics"), member, metricRequest()).andExpect(status().isForbidden());
    }

    @Test
    void profileAndPasswordChangesVerifyOldPasswordAndRevokePreviousToken() throws Exception {
        register("self_profile", "13900000105");
        String token = login("self_profile");
        send(put(AUTH + "/profile"), token, Map.of("realName", "新姓名", "phone", "13800138001"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("手机号已被注册"));
        send(put(AUTH + "/profile"), token, Map.of("realName", "新姓名", "phone", "13900000106",
                        "email", "member@example.org", "avatar", "/avatar/member.png"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value("member@example.org"));
        mvc.perform(authorized(get(AUTH + "/me"), token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.realName").value("新姓名"))
                .andExpect(jsonPath("$.data.phone").value("13900000106"));
        send(put(AUTH + "/password"), token, Map.of("oldPassword", "incorrect", "newPassword", "updated_123"))
                .andExpect(status().isBadRequest());
        send(put(AUTH + "/password"), token, Map.of("oldPassword", DEMO_PASSWORD, "newPassword", "updated_123"))
                .andExpect(status().isOk());
        mvc.perform(authorized(get(AUTH + "/me"), token)).andExpect(status().isUnauthorized());
        send(post(AUTH + "/login"), null, Map.of("account", "self_profile", "password", DEMO_PASSWORD))
                .andExpect(status().isUnauthorized());
        assertThat(login("13900000106", "updated_123")).isNotBlank();
    }

    @Test
    @DisplayName("TC-MEM-01 前台建档、按手机号分页检索、编辑与合法状态流转")
    void staffCreatesSearchesAndUpdatesMember() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "front_desk_member", "13900000201");
        mvc.perform(authorized(get(MEMBERS).param("phone", "13900000201")
                        .param("status", "ACTIVE").param("pageSize", "1"), staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.pageNum").value(1))
                .andExpect(jsonPath("$.data.pageSize").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(member))
                .andExpect(jsonPath("$.data.records[0].memberNo").isNotEmpty());
        send(put(MEMBERS + "/" + member), staff,
                Map.of("realName", "新会员姓名", "phone", "13900000201", "points", 3000, "gender", "FEMALE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.levelName").value("金卡会员"));
        for (String state : List.of("FROZEN", "ACTIVE", "LOST", "CANCELLED")) {
            send(patch(MEMBERS + "/" + member + "/status"), staff, Map.of("status", state))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value(state));
        }
        send(patch(MEMBERS + "/" + member + "/status"), staff, Map.of("status", "ACTIVE"))
                .andExpect(status().isBadRequest());
        send(post(CARDS + "/open"), staff, openRequest(member, 2)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-MEM-02 自动计算 BMI 为 22.9 并返回在体测历史中")
    void calculateAndReadBodyMetrics() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "metric_member", "13900000202");
        send(post(MEMBERS + "/" + member + "/body-metrics"), staff, metricRequest())
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.bmi").value(22.9));
        mvc.perform(authorized(get(MEMBERS + "/" + member + "/body-metrics"), login("metric_member")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].bmi").value(22.9))
                .andExpect(jsonPath("$.data[0].recordDate").value(time.today().toString()));
        assertThat(jdbc.queryForObject("SELECT bmi FROM body_metric_record WHERE member_id = ?",
                BigDecimal.class, member)).isEqualByComparingTo("22.9");
    }

    @Test
    void coachReadsAssignedMembersAndCannotUseAnotherCoachIdentity() throws Exception {
        String coach = login("coach1");
        mvc.perform(authorized(get(MEMBERS), coach)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[*].id", containsInAnyOrder(1, 3)));
        mvc.perform(authorized(get(CARDS), coach)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].memberId", containsInAnyOrder(1, 1, 3)));
        mvc.perform(authorized(get(MEMBERS + "/2/body-metrics"), coach)).andExpect(status().isForbidden());
        Map<String, Object> otherCoach = new java.util.HashMap<>(metricRequest());
        otherCoach.put("coachId", 2);
        send(post(MEMBERS + "/1/body-metrics"), coach, otherCoach).andExpect(status().isForbidden());
        send(post(MEMBERS + "/1/body-metrics"), coach, metricRequest()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.coachId").value(1));
    }

    @Test
    void badParametersUseResultEnvelope() throws Exception {
        send(post(AUTH + "/register"), null, registration("broken_phone", "abc"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(400));
        send(post(AUTH + "/register"), null, Map.of("username", "long_utf8", "realName", "测试",
                        "phone", "13900000107", "password", "测".repeat(25)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("密码的 UTF-8 长度不能超过 72 字节"));
        String staff = login("staff");
        mvc.perform(authorized(get(MEMBERS).param("pageSize", "101"), staff))
                .andExpect(status().isBadRequest());
        mvc.perform(authorized(get(MEMBERS + "/-1"), staff)).andExpect(status().isBadRequest());
        send(post(MEMBERS + "/1/body-metrics"), staff, Map.of(
                "recordDate", time.today().toString(), "heightCm", 0, "weightKg", 70))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.data").isEmpty());
        send(post(CARDS + "/open"), staff, Map.of("memberId", 1, "planId", 2, "paymentMethod", 0))
                .andExpect(status().isBadRequest());
    }

    @Test
    void planManagementValidatesBenefitsAndPreservesIssuedCards() throws Exception {
        String admin = login("admin");
        String staff = login("staff");
        mvc.perform(authorized(get(PLANS), staff)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].cardType",
                        org.hamcrest.Matchers.hasItems("TIMES", "MONTHLY", "QUARTERLY", "YEARLY", "STORED_VALUE", "PRIVATE_PACKAGE")));
        send(post(PLANS), admin, Map.of("planCode", "INVALID", "planName", "无次数卡", "cardType", "TIMES",
                "price", 100)).andExpect(status().isBadRequest());
        long unused = ok(send(post(PLANS), admin, monthlyPlan("TEMP-P", "临时套餐"))).path("id").asLong();
        send(put(PLANS + "/" + unused), admin, monthlyPlan("TEMP-P", "新名称"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.planName").value("新名称"));
        send(delete(PLANS + "/" + unused), admin, null).andExpect(status().isOk());
        mvc.perform(authorized(get(PLANS + "/" + unused), admin)).andExpect(status().isNotFound());

        long member = createMember(staff, "plan_member", "13900000301");
        long issued = ok(send(post(PLANS), admin, monthlyPlan("ISSUED", "已售套餐"))).path("id").asLong();
        openCard(staff, member, issued);
        send(delete(PLANS + "/" + issued), admin, null).andExpect(status().isOk());
        mvc.perform(authorized(get(PLANS + "/" + issued), admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OFF_SALE"));
        send(post(CARDS + "/open"), staff, openRequest(member, issued)).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM member_card WHERE plan_id = ?", Integer.class, issued))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("TC-CARD-01 开卡有效期、财务金额、积分升等与审计一致")
    void openingCardWritesAtomicBusinessRecords() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "card_open_member", "13900000302");
        jdbc.update("UPDATE member_profile SET points = 900 WHERE id = ?", member);
        JsonNode card = openCard(staff, member, 2);
        assertThat(card.path("status").asText()).isEqualTo("ACTIVE");
        assertThat(card.path("cardNo").asText()).matches("MC[0-9]{12,}");
        LocalDate start = LocalDate.parse(card.path("startDate").asText());
        assertThat(card.path("endDate").asText()).isEqualTo(start.plusDays(30).toString());
        assertFinance(card.path("id").asLong(), "OPEN_CARD", "299.00");
        mvc.perform(authorized(get(MEMBERS + "/" + member), staff)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.points").value(1199)).andExpect(jsonPath("$.data.levelName").value("银卡会员"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE action = 'OPEN_CARD' AND detail LIKE ?",
                Integer.class, "%" + card.path("cardNo").asText() + "%")).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-CARD-02 次卡加次、储值充值、私教加课和期限续期")
    void renewCardBenefitsAndFinance() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "card_renew_member", "13900000303");
        long times = openCard(staff, member, 1).path("id").asLong();
        long stored = openCard(staff, member, 5).path("id").asLong();
        long personal = openCard(staff, member, 6).path("id").asLong();
        JsonNode monthly = openCard(staff, member, 2);
        long month = monthly.path("id").asLong();
        send(post(CARDS + "/" + times + "/renew"), staff, Map.of("paymentMethod", "CASH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.remainingTimes").value(20));
        send(post(CARDS + "/" + stored + "/renew"), staff,
                Map.of("paymentMethod", "WECHAT", "amount", new BigDecimal("500.25")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.balance").value(1050.25));
        send(post(CARDS + "/" + personal + "/renew"), staff, Map.of("paymentMethod", "ALIPAY"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.remainingTimes").value(16));
        send(post(CARDS + "/" + month + "/renew"), staff, Map.of("paymentMethod", "CASH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.endDate")
                        .value(LocalDate.parse(monthly.path("endDate").asText()).plusDays(30).toString()));
        LocalDate today = time.today();
        jdbc.update("UPDATE member_card SET start_date = ?, end_date = ?, status = 'EXPIRED' WHERE id = ?",
                today.minusDays(60).toString(), today.minusDays(30).toString(), month);
        send(post(CARDS + "/" + month + "/renew"), staff, Map.of("paymentMethod", "CASH"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.endDate").value(today.plusDays(30).toString()));
        send(post(CARDS + "/" + times + "/renew"), staff, Map.of("planId", 2, "paymentMethod", "CASH"))
                .andExpect(status().isBadRequest());
        assertFinance(times, "RENEW_CARD", "399.00");
        assertFinance(stored, "RENEW_CARD", "500.25");
        assertFinance(personal, "RENEW_CARD", "1680.00");
    }

    @Test
    @DisplayName("TC-CARD-03 冻结防重，解冻顺延实际冻结天数并清空日期")
    void freezeAndUnfreezeExtendsExpiry() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "card_freeze_member", "13900000304");
        JsonNode card = openCard(staff, member, 2);
        long id = card.path("id").asLong();
        String path = CARDS + "/" + id;
        LocalDate today = time.today();
        send(post(path + "/freeze"), staff, Map.of("reason", "外地出差"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("FROZEN"))
                .andExpect(jsonPath("$.data.frozenAt").value(today.toString()))
                .andExpect(jsonPath("$.data.remark").value("外地出差"));
        send(post(path + "/freeze"), staff, null).andExpect(status().isBadRequest());
        send(post(path + "/renew"), staff, Map.of("paymentMethod", "CASH")).andExpect(status().isBadRequest());
        jdbc.update("UPDATE member_card SET frozen_at = ? WHERE id = ?", today.minusDays(5).toString(), id);
        send(post(path + "/unfreeze"), staff, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.endDate")
                        .value(LocalDate.parse(card.path("endDate").asText()).plusDays(5).toString()))
                .andExpect(jsonPath("$.data.frozenAt").isEmpty());
        assertThat(jdbc.queryForObject("SELECT frozen_at FROM member_card WHERE id = ?", String.class, id)).isNull();
        send(post(path + "/unfreeze"), staff, null).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TC-CARD-04 挂失旧卡并补发新卡，完整继承余期、余次和余额")
    void lossAndReplacementPreserveEntitlementsAndBlockRetries() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "card_lost_member", "13900000305");
        for (int plan : List.of(5, 6)) {
            JsonNode old = openCard(staff, member, plan);
            long id = old.path("id").asLong();
            String path = CARDS + "/" + id + "/report-loss";
            JsonNode replacement = ok(send(post(path), staff, Map.of("reason", "卡片遗失")));
            assertThat(replacement.path("cardNo")).isNotEqualTo(old.path("cardNo"));
            for (String field : List.of("memberId", "planId", "cardType", "startDate", "endDate",
                    "totalTimes", "remainingTimes", "balance")) {
                assertThat(replacement.path(field)).as(field).isEqualTo(old.path(field));
            }
            assertThat(jdbc.queryForObject("SELECT status FROM member_card WHERE id = ?", String.class, id))
                    .isEqualTo("LOST");
            send(post(path), staff, null).andExpect(status().isBadRequest());
        }
    }

    @Test
    @DisplayName("TC-CARD-05 检出 7 天、3 次、100 元边界并排除冻结和过期卡")
    void alertsUseExactBoundariesAndEffectiveStatus() throws Exception {
        String staff = login("staff");
        mvc.perform(authorized(get(CARDS + "/alerts"), staff)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].alertTypes[*]",
                        org.hamcrest.Matchers.hasItems("EXPIRING_SOON", "LOW_TIMES", "LOW_BALANCE")));
        long member = createMember(staff, "card_alert_member", "13900000306");
        long month = openCard(staff, member, 2).path("id").asLong();
        long times = openCard(staff, member, 1).path("id").asLong();
        long stored = openCard(staff, member, 5).path("id").asLong();
        long expired = openCard(staff, member, 2).path("id").asLong();
        LocalDate today = time.today();
        jdbc.update("UPDATE member_card SET end_date = ? WHERE id = ?", today.plusDays(7).toString(), month);
        jdbc.update("UPDATE member_card SET remaining_times = 3 WHERE id = ?", times);
        jdbc.update("UPDATE member_card SET balance = 100.00 WHERE id = ?", stored);
        jdbc.update("UPDATE member_card SET start_date = ?, end_date = ? WHERE id = ?",
                today.minusDays(2).toString(), today.minusDays(1).toString(), expired);
        mvc.perform(authorized(get(CARDS + "/alerts").param("memberId", Long.toString(member)), staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].remainingDays").value(7));
        send(post(CARDS + "/" + month + "/freeze"), staff, null).andExpect(status().isOk());
        jdbc.update("UPDATE member_card SET remaining_times = 4 WHERE id = ?", times);
        jdbc.update("UPDATE member_card SET balance = 100.01 WHERE id = ?", stored);
        mvc.perform(authorized(get(CARDS + "/alerts").param("memberId", Long.toString(member)), staff))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void failedPurchaseRollsBackCardFinanceAndAudit() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "rollback_member", "13900000307");
        jdbc.update("UPDATE member_profile SET points = ? WHERE id = ?", Integer.MAX_VALUE, member);
        int previousAudits = jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE action = 'OPEN_CARD'", Integer.class);
        send(post(CARDS + "/open"), staff, openRequest(member, 2)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("会员积分超出允许范围"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM member_card WHERE member_id = ?", Integer.class, member))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM finance_transaction WHERE member_id = ?", Integer.class, member))
                .isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM audit_log WHERE action = 'OPEN_CARD'", Integer.class))
                .isEqualTo(previousAudits);
        assertThat(jdbc.queryForObject("SELECT points FROM member_profile WHERE id = ?", Integer.class, member))
                .isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void simultaneousPurchasesKeepUniqueNumbersAndBothPointIncrements() throws Exception {
        String staff = login("staff");
        long member = createMember(staff, "concurrent_member", "13900000308");
        Callable<JsonNode> purchase = () -> openCard(staff, member, 2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(purchase);
            var second = executor.submit(purchase);
            assertThat(first.get(15, TimeUnit.SECONDS).path("cardNo"))
                    .isNotEqualTo(second.get(15, TimeUnit.SECONDS).path("cardNo"));
        }
        assertThat(jdbc.queryForObject("SELECT points FROM member_profile WHERE id = ?", Integer.class, member))
                .isEqualTo(598);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM finance_transaction WHERE member_id = ?", Integer.class, member))
                .isEqualTo(2);
    }

    @Test
    void initializesAllTablesAndDoesNotReseedExistingDatabase() throws Exception {
        assertThat(Files.isRegularFile(testDirectory.resolve("sqlite/core-tests.db"))).isTrue();
        assertThat(jdbc.queryForObject("PRAGMA journal_mode", String.class)).isEqualToIgnoringCase("wal");
        assertThat(jdbc.queryForObject("PRAGMA foreign_keys", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("PRAGMA busy_timeout", Integer.class)).isEqualTo(5000);
        assertThat(jdbc.queryForList("""
                SELECT name FROM sqlite_master WHERE type = 'table' AND name != 'sqlite_sequence'
                """, String.class)).containsExactlyInAnyOrder("sys_user", "member_profile", "coach_profile",
                "body_metric_record", "card_plan", "member_card", "course", "course_schedule", "course_booking",
                "private_training_booking", "checkin_record", "finance_transaction", "announcement",
                "sys_notification", "feedback_record", "audit_log", "gym_store", "gym_equipment");
        assertThat(jdbc.queryForList("PRAGMA foreign_key_check")).isEmpty();
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO sys_notification (user_id, title, content, biz_type, created_at)
                VALUES (-1, '测试', '测试', 'TEST', '2026-01-01T00:00:00+08:00')
                """)).isInstanceOf(DataIntegrityViolationException.class);
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user", Integer.class);
        initializer.run(new DefaultApplicationArguments());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM sys_user", Integer.class)).isEqualTo(before);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(DISTINCT substr(created_at, 1, 7)) FROM finance_transaction WHERE tx_no LIKE 'DEMO-%'
                """, Integer.class)).isGreaterThanOrEqualTo(4);
    }

    @Test
    void exposesOpenApiHealthAndCorsPreflight() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(options(MEMBERS).header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
        }
        return mvc.perform(authorized(request, token));
    }

    private MockHttpServletRequestBuilder authorized(MockHttpServletRequestBuilder request, String token) {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return request;
    }

    private JsonNode ok(ResultActions response) throws Exception {
        byte[] body = response.andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsByteArray();
        return json.readTree(body).path("data");
    }

    private String login(String account) throws Exception {
        return login(account, DEMO_PASSWORD);
    }

    private String login(String account, String password) throws Exception {
        return ok(send(post(AUTH + "/login"), null, Map.of("account", account, "password", password)))
                .path("token").asText();
    }

    private JsonNode register(String username, String phone) throws Exception {
        return ok(send(post(AUTH + "/register"), null, registration(username, phone)));
    }

    private long createMember(String staff, String username, String phone) throws Exception {
        return ok(send(post(MEMBERS), staff, registration(username, phone))).path("id").asLong();
    }

    private Map<String, Object> registration(String username, String phone) {
        return Map.of("username", username, "password", DEMO_PASSWORD, "realName", "测试会员", "phone", phone);
    }

    private Map<String, Object> metricRequest() {
        return Map.of("recordDate", time.today().toString(), "heightCm", new BigDecimal("175.0"),
                "weightKg", new BigDecimal("70.0"), "bodyFatRate", new BigDecimal("21.5"));
    }

    private Map<String, Object> monthlyPlan(String code, String name) {
        return Map.of("planCode", code, "planName", name, "cardType", "MONTHLY", "price", 120, "durationDays", 30);
    }

    private Map<String, Object> openRequest(long member, long plan) {
        return Map.of("memberId", member, "planId", plan, "paymentMethod", "WECHAT");
    }

    private JsonNode openCard(String staff, long member, long plan) throws Exception {
        return ok(send(post(CARDS + "/open"), staff, openRequest(member, plan)));
    }

    private void assertFinance(long card, String type, String amount) {
        assertThat(jdbc.queryForObject("""
                SELECT amount FROM finance_transaction
                WHERE card_id = ? AND tx_type = ? AND status = 'SUCCESS' AND operator_id = 2
                ORDER BY id DESC LIMIT 1
                """, BigDecimal.class, card, type)).isEqualByComparingTo(amount);
    }
}
