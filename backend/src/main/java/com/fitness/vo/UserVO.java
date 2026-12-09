package com.fitness.vo;

import com.fitness.common.enums.Role;

/** 用户基本信息与对应档案 ID。 */
public final class UserVO {
    private final Long id;
    private final String username;
    private final String realName;
    private final String phone;
    private final String email;
    private final String avatar;
    private final Role role;
    private final Long memberId;
    private final Long coachId;
    private final String memberNo;

    public UserVO(Long id, String username, String realName, String phone, String email,
                  String avatar, Role role, Long memberId, Long coachId, String memberNo) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.phone = phone;
        this.email = email;
        this.avatar = avatar;
        this.role = role;
        this.memberId = memberId;
        this.coachId = coachId;
        this.memberNo = memberNo;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getRealName() {
        return realName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAvatar() {
        return avatar;
    }

    public Role getRole() {
        return role;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getCoachId() {
        return coachId;
    }

    public String getMemberNo() {
        return memberNo;
    }
}
