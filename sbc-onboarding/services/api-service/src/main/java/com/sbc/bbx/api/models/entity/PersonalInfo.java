package com.sbc.bbx.api.models.entity;
//object con personal_info (fullName/email/mobile)
import lombok.Data;

@Data
public class PersonalInfo {
    private String fullName;
    private String email;
    private String mobile;
}
