package com.sbc.bbx.api.models.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AccountCreatedReply {

    private String id;
    private String customerId;
    private String accountNum;
    private String accountType;
    private BigDecimal balance;
    private Instant createdAt;
}