package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.Passwords;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.CoachStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.CoachRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.entity.CoachProfile;
import com.fitness.entity.SysUser;
import com.fitness.mapper.CoachProfileMapper;
import com.fitness.mapper.CoachReportMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.mapper.SysUserMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.CoachService;
import com.fitness.service.CourseService;
import com.fitness.service.MemberService;
import com.fitness.service.PrivateTrainingService;
import com.fitness.vo.CoachVO;
import com.fitness.vo.CoachWorkbenchVO;
import com.fitness.vo.MemberVO;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 维护教练档案，并汇总本人周排班与月度授课数据。 */
@Service
public class CoachServiceImpl implements CoachService {
    private static final BigDecimal DEFAULT_HOURLY_RATE = new BigDecimal("200.00");
    private static final BigDecimal DEFAULT_RATING = new BigDecimal("5.00");

    private final CoachProfileMapper coaches;
    private final SysUserMapper users;
    private final MemberProfileMapper members;
    private final CoachReportMapper reports;
    private final AccountDirectory accounts;
    private final BCryptPasswordEncoder encoder;
    private final MemberAccess access;
    private final MemberService memberService;
    private final CourseService courses;
    private final PrivateTrainingService privateTrainings;
    private final AuditLogService audit;
    private final BusinessTime time;

    public CoachServiceImpl(CoachProfileMapper coaches, SysUserMapper users, MemberProfileMapper members,
                            CoachReportMapper reports, AccountDirectory accounts, BCryptPasswordEncoder encoder,
                            MemberAccess access, MemberService memberService, CourseService courses,
                            PrivateTrainingService privateTrainings, AuditLogService audit, BusinessTime time) {
        this.coaches = coaches;
        this.users = users;
        this.members = members;
        this.reports = reports;
        this.accounts = accounts;
        this.encoder = encoder;
        this.access = access;
        this.memberService = memberService;
        this.courses = courses;
        this.privateTrainings = privateTrainings;
        this.audit = audit;
        this.time = time;
    }

    @Override
    public List<CoachVO> list(CoachStatus status, LoginUser operator) {
        boolean publicDirectory = operator.getRole() == Role.MEMBER || operator.getRole() == Role.COACH;
        CoachStatus visibleStatus = publicDirectory ? CoachStatus.ACTIVE : status;
        return coaches.selectList(Wrappers.<CoachProfile>lambdaQuery()
                        .eq(visibleStatus != null, CoachProfile::getStatus, visibleStatus)
                        .apply(publicDirectory, "user_id IN (SELECT id FROM sys_user WHERE status = {0})",
                                AccountStatus.ACTIVE.name())
                        .orderByAsc(CoachProfile::getId))
                .stream().map(coach -> toView(coach, users.selectById(coach.getUserId()))).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoachVO create(CoachRequest request, LoginUser operator) {
        String now = time.now();
        SysUser user = resolveAccount(request, now);
        if (users.findCoachId(user.getId()) != null) {
            throw new BusinessException("该账号已建立教练档案");
        }
        CoachProfile coach = new CoachProfile();
        coach.setUserId(user.getId());
        coach.setCoachNo(String.format(Locale.ROOT, "C%d%03d", time.today().getYear(), user.getId()));
        coach.setCreatedAt(now);
        coach.setHourlyRate(DEFAULT_HOURLY_RATE);
        coach.setAvgRating(DEFAULT_RATING);
        coach.setStatus(CoachStatus.ACTIVE);
        applyProfile(coach, request);
        coaches.insert(coach);
        audit.record(operator, "COACH", "CREATE", "新建教练档案 " + coach.getCoachNo());
        return toView(coach, user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoachVO update(long id, CoachRequest request, LoginUser operator) {
        CoachProfile coach = requireCoach(id);
        if (request.getAccount() != null || request.getUserId() != null && !request.getUserId().equals(coach.getUserId())) {
            throw new BusinessException("不能更换教练档案的关联账号");
        }
        applyProfile(coach, request);
        coaches.updateById(coach);
        audit.record(operator, "COACH", "UPDATE", "更新教练档案 " + coach.getCoachNo());
        return toView(coach, users.selectById(coach.getUserId()));
    }

    @Override
    @Transactional(readOnly = true)
    public CoachWorkbenchVO summary(Long coachId, LocalDate weekStart, YearMonth month, LoginUser operator) {
        Long owner = coachId;
        if (operator.getRole() == Role.COACH) {
            owner = access.requireCoachId(operator);
            if (coachId != null && !coachId.equals(owner)) {
                throw BusinessException.forbidden("无权查看其他教练的工作台");
            }
        }
        if (owner == null) {
            throw new BusinessException("请选择教练");
        }

        CoachProfile coach = requireCoach(owner);
        LocalDate firstDay = (weekStart == null ? time.today() : weekStart)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        YearMonth reportMonth = month == null ? YearMonth.from(time.today()) : month;
        String start = reportMonth.atDay(1).toString();
        String end = reportMonth.plusMonths(1).atDay(1).toString();
        long privateLessons = reports.completedPrivate(owner, start, end);
        List<MemberVO> students = members.findAssignedMemberIds(owner).stream()
                .map(id -> memberService.get(id, operator)).toList();
        return new CoachWorkbenchVO(owner, firstDay.toString(), reportMonth.toString(),
                courses.listSchedules(null, owner, firstDay, firstDay.plusDays(6), null),
                privateTrainings.coachWeek(owner, firstDay, firstDay.plusDays(6)), students,
                reports.completedGroup(owner, start, end), privateLessons,
                reports.groupVisits(owner, start, end) + privateLessons, coach.getAvgRating(),
                reports.monthlyRating(owner, start, end));
    }

    private SysUser resolveAccount(CoachRequest request, String now) {
        if (request.getUserId() != null) {
            if (request.getAccount() != null) {
                throw new BusinessException("已有教练账号和新建账号只能选择一项");
            }
            SysUser user = users.selectById(request.getUserId());
            if (user == null || user.getRole() != Role.COACH) {
                throw new BusinessException("请选择有效的教练账号");
            }
            return user;
        }
        RegisterRequest account = request.getAccount();
        if (account == null) {
            throw new BusinessException("请选择教练账号或填写新账号资料");
        }
        if (users.exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, account.getUsername()))) {
            throw new BusinessException("用户名已被注册");
        }
        accounts.requireAvailablePhone(account.getPhone(), null);
        Passwords.validateLength(account.getPassword());
        SysUser user = new SysUser();
        user.setUsername(account.getUsername());
        user.setPasswordHash(encoder.encode(account.getPassword()));
        user.setRole(Role.COACH);
        user.setStatus(AccountStatus.ACTIVE);
        user.setRealName(account.getRealName().trim());
        user.setPhone(account.getPhone());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        users.insert(user);
        return user;
    }

    private void applyProfile(CoachProfile coach, CoachRequest request) {
        if (request.getCoachNo() != null && !request.getCoachNo().isBlank()) {
            coach.setCoachNo(request.getCoachNo().trim());
        }
        coach.setSpecialty(request.getSpecialty().trim());
        coach.setCertification(request.getCertification());
        coach.setBio(request.getBio());
        if (request.getHourlyRate() != null) {
            coach.setHourlyRate(request.getHourlyRate());
        }
        if (request.getStatus() != null) {
            coach.setStatus(request.getStatus());
        }
        coach.setUpdatedAt(time.now());
    }

    private CoachProfile requireCoach(long id) {
        CoachProfile coach = coaches.selectById(id);
        if (coach == null) {
            throw BusinessException.notFound("教练档案不存在");
        }
        return coach;
    }

    private CoachVO toView(CoachProfile coach, SysUser user) {
        return new CoachVO(coach.getId(), coach.getUserId(), coach.getCoachNo(), coach.getSpecialty(),
                coach.getCertification(), coach.getHourlyRate(), coach.getBio(), coach.getAvgRating(), coach.getStatus(),
                coach.getCreatedAt(), coach.getUpdatedAt(), user.getRealName());
    }
}
