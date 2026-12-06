package com.sbc.bbx.api.models.dto.event;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountOpenedEventData {

    private String accountId;
    private String customerId;
    private String accountNum;
    private String accountType;
    private BigDecimal balance;
    private String email;
    private String fullName;
}