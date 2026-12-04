package com.sbc.bbx.api.models.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
public class AccountInfo {
    private String id;
    private String accountNum;
    private String type;
    private BigDecimal balance;
    private Instant createdAt;
}
