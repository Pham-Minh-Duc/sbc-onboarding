package com.sbc.bbx.data.models.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountCreatedReply {

    private String id;
    private String customerId;
    private String accountNum;
    private String accountType;
    private BigDecimal balance;
    private Instant createdAt;
}