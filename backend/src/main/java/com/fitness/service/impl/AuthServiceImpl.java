package com.fitness.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fitness.common.BusinessTime;
import com.fitness.common.Passwords;
import com.fitness.common.enums.AccountStatus;
import com.fitness.common.enums.Role;
import com.fitness.common.exception.BusinessException;
import com.fitness.config.security.JwtTokens;
import com.fitness.config.security.LoginUser;
import com.fitness.dto.ChangePasswordRequest;
import com.fitness.dto.LoginRequest;
import com.fitness.dto.RegisterRequest;
import com.fitness.dto.SmsLoginRequest;
import com.fitness.dto.UpdateProfileRequest;
import com.fitness.entity.MemberProfile;
import com.fitness.entity.SysUser;
import com.fitness.mapper.MemberProfileMapper;
import com.fitness.mapper.SysUserMapper;
import com.fitness.service.AuditLogService;
import com.fitness.service.AuthService;
import com.fitness.service.MemberService;
import com.fitness.vo.LoginVO;
import com.fitness.vo.MemberVO;
import com.fitness.vo.UserVO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 负责身份验证、用户资料与密码维护。 */
@Service
public class AuthServiceImpl implements AuthService {
    private final SysUserMapper users;
    private final MemberProfileMapper profiles;
    private final BCryptPasswordEncoder encoder;
    private final JwtTokens tokens;
    private final MemberService memberService;
    private final AccountDirectory accounts;
    private final AuditLogService audit;
    private final BusinessTime time;
    private final boolean demoSmsLoginEnabled;
    private final String dummyPasswordHash;

    public AuthServiceImpl(SysUserMapper users, MemberProfileMapper profiles, BCryptPasswordEncoder encoder,
                           JwtTokens tokens, MemberService memberService, AccountDirectory accounts,
                           AuditLogService audit, BusinessTime time,
                           @Value("${fitness.auth.demo-sms-login-enabled}") boolean demoSmsLoginEnabled) {
        this.users = users;
        this.profiles = profiles;
        this.encoder = encoder;
        this.tokens = tokens;
        this.memberService = memberService;
        this.accounts = accounts;
        this.audit = audit;
        this.time = time;
        this.demoSmsLoginEnabled = demoSmsLoginEnabled;
        this.dummyPasswordHash = encoder.encode(UUID.randomUUID().toString());
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String account = request.getAccount().trim();
        SysUser user = users.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, account).or().eq(SysUser::getPhone, account));
        String hash = user == null ? dummyPasswordHash : user.getPasswordHash();
        if (!matches(request.getPassword(), hash) || user == null) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        return issueLogin(user);
    }

    /** 演示验证码不校验短信内容，必须先检查开关和会员身份。 */
    @Override
    public LoginVO smsLogin(SmsLoginRequest request) {
        if (!demoSmsLoginEnabled) {
            throw BusinessException.forbidden("当前环境未开启演示验证码登录");
        }
        SysUser user = users.selectOne(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getPhone, request.getPhone()));
        if (user == null) {
            throw BusinessException.unauthorized("手机号未注册或账号不存在");
        }
        if (user.getRole() != Role.MEMBER) {
            throw BusinessException.forbidden("该账号请使用账号密码登录");
        }
        LoginVO login = issueLogin(user);
        audit.record(toLoginUser(user, login.getUser().getMemberId(), null), "AUTH", "SMS_LOGIN", "会员演示验证码登录");
        return login;
    }

    @Override
    public void logout(LoginUser operator) {
        audit.record(operator, "AUTH", "LOGOUT", "退出登录");
    }

    /** 两种登录方式共用账号状态校验、令牌签发和资料组装。 */
    private LoginVO issueLogin(SysUser user) {
        requireActive(user);
        return new LoginVO(tokens.issue(user), toView(user, memberProfile(user), coachId(user)));
    }

    @Override
    public UserVO register(RegisterRequest request) {
        MemberVO member = memberService.register(request);
        return new UserVO(member.getUserId(), member.getUsername(), member.getRealName(), member.getPhone(),
                member.getEmail(), null, Role.MEMBER, member.getId(), null, member.getMemberNo());
    }

    @Override
    public LoginUser authenticate(String token) {
        try {
            Claims claims = tokens.parse(token);
            SysUser user = requireActive(users.selectById(Long.parseLong(claims.getSubject())));
            if (!tokens.matchesAccount(claims, user)) {
                throw BusinessException.unauthorized("登录凭证已失效，请重新登录");
            }
            MemberProfile member = memberProfile(user);
            return toLoginUser(user, member == null ? null : member.getId(), coachId(user));
        } catch (JwtException | IllegalArgumentException error) {
            throw BusinessException.unauthorized("登录凭证无效或已过期");
        }
    }

    @Override
    public UserVO me(LoginUser operator) {
        SysUser user = requireActive(users.selectById(operator.getUserId()));
        return toView(user, memberProfile(user), operator.getCoachId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(UpdateProfileRequest request, LoginUser operator) {
        SysUser user = requireActive(users.selectById(operator.getUserId()));
        accounts.requireAvailablePhone(request.getPhone(), user.getId());
        String realName = request.getRealName().trim();
        users.update(Wrappers.<SysUser>lambdaUpdate().eq(SysUser::getId, user.getId())
                .set(SysUser::getRealName, realName)
                .set(SysUser::getPhone, request.getPhone())
                .set(SysUser::getEmail, request.getEmail())
                .set(SysUser::getAvatar, request.getAvatar())
                .set(SysUser::getUpdatedAt, time.now()));
        user.setRealName(realName);
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setAvatar(request.getAvatar());
        audit.record(operator, "AUTH", "UPDATE_PROFILE", "更新个人资料");
        return toView(user, memberProfile(user), operator.getCoachId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request, LoginUser operator) {
        SysUser user = requireActive(users.selectById(operator.getUserId()));
        if (!matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException("旧密码错误");
        }
        Passwords.validateLength(request.getNewPassword());
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException("新密码须与旧密码不同");
        }
        users.update(Wrappers.<SysUser>lambdaUpdate().eq(SysUser::getId, user.getId())
                .set(SysUser::getPasswordHash, encoder.encode(request.getNewPassword()))
                .set(SysUser::getUpdatedAt, time.now()));
        audit.record(operator, "AUTH", "CHANGE_PASSWORD", "更新登录密码");
    }

    private boolean matches(String password, String hash) {
        return Passwords.fitsBcrypt(password) && encoder.matches(password, hash);
    }

    private SysUser requireActive(SysUser user) {
        if (user == null) {
            throw BusinessException.unauthorized("登录账号不存在");
        }
        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw BusinessException.unauthorized("账号已停用");
        }
        return user;
    }

    private MemberProfile memberProfile(SysUser user) {
        if (user.getRole() != Role.MEMBER) {
            return null;
        }
        return profiles.selectOne(Wrappers.<MemberProfile>lambdaQuery().eq(MemberProfile::getUserId, user.getId()));
    }

    private Long coachId(SysUser user) {
        return user.getRole() == Role.COACH ? users.findCoachId(user.getId()) : null;
    }

    private LoginUser toLoginUser(SysUser user, Long memberId, Long coachId) {
        return new LoginUser(user.getId(), user.getUsername(), user.getRealName(), user.getRole(), memberId, coachId);
    }

    private UserVO toView(SysUser user, MemberProfile member, Long coachId) {
        return new UserVO(user.getId(), user.getUsername(), user.getRealName(), user.getPhone(), user.getEmail(),
                user.getAvatar(), user.getRole(), member == null ? null : member.getId(), coachId,
                member == null ? null : member.getMemberNo());
    }
}
