package com.fitness.vo;

import com.fitness.common.enums.Gender;
import com.fitness.common.enums.MemberStatus;

/** 会员档案及关联联系方式。 */
public final class MemberVO {
    private final Long id;
    private final Long userId;
    private final String memberNo;
    private final String username;
    private final String realName;
    private final String phone;
    private final String email;
    private final Gender gender;
    private final String birthDate;
    private final String emergencyContact;
    private final String healthNote;
    private final String levelName;
    private final Integer points;
    private final MemberStatus status;
    private final String createdAt;
    private final String updatedAt;

    public MemberVO(Long id, Long userId, String memberNo, String username, String realName,
                    String phone, String email, Gender gender, String birthDate,
                    String emergencyContact, String healthNote, String levelName, Integer points,
                    MemberStatus status, String createdAt, String updatedAt) {
        this.id = id;
        this.userId = userId;
        this.memberNo = memberNo;
        this.username = username;
        this.realName = realName;
        this.phone = phone;
        this.email = email;
        this.gender = gender;
        this.birthDate = birthDate;
        this.emergencyContact = emergencyContact;
        this.healthNote = healthNote;
        this.levelName = levelName;
        this.points = points;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getMemberNo() {
        return memberNo;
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

    public Gender getGender() {
        return gender;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public String getHealthNote() {
        return healthNote;
    }

    public String getLevelName() {
        return levelName;
    }

    public Integer getPoints() {
        return points;
    }

    public MemberStatus getStatus() {
        return status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }
}
