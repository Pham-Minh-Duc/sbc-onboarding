package com.sbc.bbx.api.models.entity;

import lombok.Builder;
import lombok.Data;

@Data
public class PersonalInfo {
    private String fullName;
    private String email;
    private String mobile;
}
