package com.fitness.dto;

import com.fitness.common.enums.CoachStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 教练档案维护参数。 */
public class CoachRequest {
    @Positive(message = "教练账号必须大于 0")
    private Long userId;

    @Size(max = 40, message = "教练工号长度不能超过 40 个字符")
    private String coachNo;

    @NotBlank(message = "专长不能为空")
    @Size(max = 200, message = "专长长度不能超过 200 个字符")
    private String specialty;

    @Size(max = 200, message = "资质证书长度不能超过 200 个字符")
    private String certification;

    @PositiveOrZero(message = "课时费不得为负数")
    @Digits(integer = 8, fraction = 2, message = "课时费最多 8 位整数和 2 位小数")
    private BigDecimal hourlyRate;

    @Size(max = 1000, message = "教练简介长度不能超过 1000 个字符")
    private String bio;

    private CoachStatus status;

    @Valid
    private RegisterRequest account;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getCoachNo() {
        return coachNo;
    }

    public void setCoachNo(String coachNo) {
        this.coachNo = coachNo;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public String getCertification() {
        return certification;
    }

    public void setCertification(String certification) {
        this.certification = certification;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public CoachStatus getStatus() {
        return status;
    }

    public void setStatus(CoachStatus status) {
        this.status = status;
    }

    public RegisterRequest getAccount() {
        return account;
    }

    public void setAccount(RegisterRequest account) {
        this.account = account;
    }
}
