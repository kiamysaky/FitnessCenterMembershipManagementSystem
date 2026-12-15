package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.MemberLevel;
import com.fitness.common.Passwords;
import com.fitness.common.api.PageResult;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Gender;
import com.fitness.common.enums.MemberStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.BodyMetricRequest;
import com.fitness.dto.CreateMemberRequest;
import com.fitness.dto.MemberSearchRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.dto.UpdateMemberRequest;
import com.fitness.entity.BodyMetricRecord;
import com.fitness.entity.MemberProfile;
import com.fitness.entity.SysUser;
import com.fitness.mapper.BodyMetricRecordMapper;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.mapper.SysUserMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.MemberService;
import com.fitness.vo.BodyMetricVO;
import com.fitness.vo.MemberVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 处理会员账号、档案、状态和体测记录。 */
@Service
public class MemberServiceImpl implements MemberService {
    private static final BigDecimal MAX_BMI = new BigDecimal("999.9");

    private final MemberProfileMapper members;
    private final SysUserMapper users;
    private final BodyMetricRecordMapper metrics;
    private final BCryptPasswordEncoder encoder;
    private final AccountDirectory accounts;
    private final MemberAccess access;
    private final AuditLogService audit;
    private final BusinessTime time;

    public MemberServiceImpl(MemberProfileMapper members, SysUserMapper users, BodyMetricRecordMapper metrics,
                             BCryptPasswordEncoder encoder, AccountDirectory accounts, MemberAccess access,
                             AuditLogService audit, BusinessTime time) {
        this.members = members;
        this.users = users;
        this.metrics = metrics;
        this.encoder = encoder;
        this.accounts = accounts;
        this.access = access;
        this.audit = audit;
        this.time = time;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO register(RegisterRequest request) {
        return createAccountAndProfile(request, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO create(CreateMemberRequest request, LoginUser operator) {
        return createAccountAndProfile(request, request, operator);
    }

    @Override
    public PageResult<MemberVO> search(MemberSearchRequest request, LoginUser operator) {
        Long coachId = operator.getRole() == Role.COACH ? access.requireCoachId(operator) : null;
        long offset = (request.getPageNum() - 1L) * request.getPageSize();
        long total = members.countMatching(request, coachId);
        List<MemberProfile> profiles = offset < total ? members.findMatching(request, coachId, offset) : List.of();
        Map<Long, SysUser> relatedUsers = profiles.isEmpty() ? Map.of() : users.selectByIds(
                        profiles.stream().map(MemberProfile::getUserId).toList()).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));
        List<MemberVO> records = profiles.stream().map(p -> toView(p, relatedUsers.get(p.getUserId()))).toList();
        return new PageResult<>(records, total, request.getPageNum(), request.getPageSize());
    }

    @Override
    public MemberVO get(long memberId, LoginUser operator) {
        if (operator.getRole() == Role.COACH) {
            access.requireStudent(memberId, access.requireCoachId(operator));
        } else {
            access.requireVisible(memberId, operator);
        }
        MemberProfile profile = requireMember(memberId);
        return toView(profile, users.selectById(profile.getUserId()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO update(long memberId, UpdateMemberRequest request, LoginUser operator) {
        MemberProfile profile = requireMember(memberId);
        SysUser user = users.selectById(profile.getUserId());
        accounts.requireAvailablePhone(request.getPhone(), user.getId());
        String now = time.now();
        user.setPhone(request.getPhone());
        user.setRealName(request.getRealName().trim());
        user.setUpdatedAt(now);
        users.updateById(user);

        if (request.getGender() != null) {
            profile.setGender(request.getGender());
        }
        setProfileDetails(profile, request.getBirthDate(), request.getEmergencyContact(), request.getHealthNote());
        if (request.getPoints() != null) {
            profile.setPoints(request.getPoints());
            profile.setLevelName(MemberLevel.forPoints(request.getPoints()));
        }
        profile.setUpdatedAt(now);
        members.updateById(profile);
        audit.record(operator, "MEMBER", "UPDATE_MEMBER", "会员 ID " + memberId);
        return toView(profile, user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO changeStatus(long memberId, MemberStatus status, LoginUser operator) {
        MemberProfile profile = requireMember(memberId);
        MemberStatus previous = profile.getStatus();
        if (previous != status) {
            boolean allowed = switch (previous) {
                case ACTIVE -> true;
                case FROZEN, LOST -> status == MemberStatus.ACTIVE || status == MemberStatus.CANCELLED;
                case CANCELLED -> false;
            };
            if (!allowed) {
                throw new BusinessException("会员状态不允许从 " + previous + " 变更为 " + status);
            }
            profile.setStatus(status);
            profile.setUpdatedAt(time.now());
            members.updateById(profile);
            audit.record(operator, "MEMBER", "CHANGE_STATUS", "会员 ID " + memberId + "，状态 " + previous + " → " + status);
        }
        return toView(profile, users.selectById(profile.getUserId()));
    }

    @Override
    public List<BodyMetricVO> listMetrics(long memberId, LoginUser operator) {
        access.requireVisible(memberId, operator);
        requireMember(memberId);
        return metrics.selectList(Wrappers.<BodyMetricRecord>lambdaQuery()
                        .eq(BodyMetricRecord::getMemberId, memberId)
                        .orderByAsc(BodyMetricRecord::getRecordDate, BodyMetricRecord::getId)).stream()
                .map(this::toMetricView).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BodyMetricVO addMetric(long memberId, BodyMetricRequest request, LoginUser operator) {
        access.requireVisible(memberId, operator);
        requireMember(memberId);
        Long coachId = request.getCoachId();
        if (operator.getRole() == Role.COACH) {
            long ownCoachId = access.requireCoachId(operator);
            if (coachId != null && coachId != ownCoachId) {
                throw BusinessException.forbidden("教练只能以本人身份录入体测");
            }
            coachId = ownCoachId;
        } else if (coachId != null && !users.coachExists(coachId)) {
            throw BusinessException.notFound("教练档案不存在");
        }

        BigDecimal heightMetres = request.getHeightCm().movePointLeft(2);
        BigDecimal bmi = request.getWeightKg().divide(heightMetres.pow(2), 1, RoundingMode.HALF_UP);
        if (bmi.signum() <= 0 || bmi.compareTo(MAX_BMI) > 0) {
            throw new BusinessException("身高和体重计算出的 BMI 超出记录范围");
        }
        BodyMetricRecord record = new BodyMetricRecord();
        record.setMemberId(memberId);
        record.setCoachId(coachId);
        record.setRecordDate(request.getRecordDate().toString());
        record.setHeightCm(request.getHeightCm());
        record.setWeightKg(request.getWeightKg());
        record.setBmi(bmi);
        record.setBodyFatRate(request.getBodyFatRate());
        record.setMuscleMassKg(request.getMuscleMassKg());
        record.setBasalMetabolism(request.getBasalMetabolism());
        record.setRemark(request.getRemark());
        record.setCreatedAt(time.now());
        metrics.insert(record);
        audit.record(operator, "MEMBER", "ADD_BODY_METRIC", "体测记录 ID " + record.getId() + "，会员 ID " + memberId);
        return toMetricView(record);
    }

    private MemberVO createAccountAndProfile(RegisterRequest request, CreateMemberRequest details, LoginUser operator) {
        if (users.exists(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUsername, request.getUsername()))) {
            throw new BusinessException("用户名已被注册");
        }
        accounts.requireAvailablePhone(request.getPhone(), null);
        Passwords.validateLength(request.getPassword());
        String now = time.now();
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPasswordHash(encoder.encode(request.getPassword()));
        user.setRole(Role.MEMBER);
        user.setStatus(AccountStatus.ACTIVE);
        user.setRealName(request.getRealName().trim());
        user.setPhone(request.getPhone());
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        users.insert(user);

        MemberProfile profile = new MemberProfile();
        profile.setUserId(user.getId());
        profile.setMemberNo(String.format(Locale.ROOT, "M%d%04d", time.today().getYear(), user.getId()));
        profile.setGender(Gender.UNKNOWN);
        if (details != null) {
            if (details.getGender() != null) {
                profile.setGender(details.getGender());
            }
            setProfileDetails(profile, details.getBirthDate(), details.getEmergencyContact(), details.getHealthNote());
        }
        profile.setPoints(0);
        profile.setLevelName(MemberLevel.forPoints(0));
        profile.setStatus(MemberStatus.ACTIVE);
        profile.setCreatedAt(now);
        profile.setUpdatedAt(now);
        members.insert(profile);
        if (operator == null) {
            LoginUser registrant = new LoginUser(user.getId(), user.getUsername(), user.getRealName(),
                    Role.MEMBER, profile.getId(), null);
            audit.record(registrant, "AUTH", "REGISTER", "注册会员 " + profile.getMemberNo());
        } else {
            audit.record(operator, "MEMBER", "CREATE_MEMBER", "新建会员 " + profile.getMemberNo());
        }
        return toView(profile, user);
    }

    private MemberProfile requireMember(long memberId) {
        MemberProfile profile = members.selectById(memberId);
        if (profile == null) {
            throw BusinessException.notFound("会员档案不存在");
        }
        return profile;
    }

    private void setProfileDetails(MemberProfile profile, LocalDate birthDate, String emergencyContact, String healthNote) {
        profile.setBirthDate(birthDate == null ? null : birthDate.toString());
        profile.setEmergencyContact(emergencyContact);
        profile.setHealthNote(healthNote);
    }

    private MemberVO toView(MemberProfile profile, SysUser user) {
        return new MemberVO(profile.getId(), profile.getUserId(), profile.getMemberNo(), user.getUsername(),
                user.getRealName(), user.getPhone(), user.getEmail(), profile.getGender(), profile.getBirthDate(),
                profile.getEmergencyContact(), profile.getHealthNote(), profile.getLevelName(), profile.getPoints(),
                profile.getStatus(), profile.getCreatedAt(), profile.getUpdatedAt());
    }

    private BodyMetricVO toMetricView(BodyMetricRecord record) {
        return new BodyMetricVO(record.getId(), record.getMemberId(), record.getCoachId(), record.getRecordDate(),
                record.getHeightCm(), record.getWeightKg(), record.getBmi().setScale(1), record.getBodyFatRate(),
                record.getMuscleMassKg(), record.getBasalMetabolism(), record.getRemark(), record.getCreatedAt());
    }
}
