package com.fitness.dto;

import com.fitness.common.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class UpdateMemberRequest {
    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "长度不能超过 50 个字符")
    private String realName;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "[0-9]{11}", message = "请输入 11 位手机号")
    private String phone;

    private Gender gender;

    @PastOrPresent(message = "出生日期不能晚于今天")
    private LocalDate birthDate;

    @Size(max = 100, message = "长度不能超过 100 个字符")
    private String emergencyContact;

    @Size(max = 500, message = "长度不能超过 500 个字符")
    private String healthNote;

    @PositiveOrZero(message = "积分不得为负数")
    private Integer points;

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public String getHealthNote() {
        return healthNote;
    }

    public void setHealthNote(String healthNote) {
        this.healthNote = healthNote;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }
}
