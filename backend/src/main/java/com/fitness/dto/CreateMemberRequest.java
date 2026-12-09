package com.fitness.dto;

import com.fitness.common.enums.Gender;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CreateMemberRequest extends RegisterRequest {
    private Gender gender;

    @PastOrPresent(message = "出生日期不能晚于今天")
    private LocalDate birthDate;

    @Size(max = 100, message = "长度不能超过 100 个字符")
    private String emergencyContact;

    @Size(max = 500, message = "长度不能超过 500 个字符")
    private String healthNote;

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
}
