package com.sbc.bbx.api.models.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountResponse {

    private String id;
    private String customerId;
    private String accountNum;
    private String accountType;
    private BigDecimal balance;
    private Instant createdAt;
}