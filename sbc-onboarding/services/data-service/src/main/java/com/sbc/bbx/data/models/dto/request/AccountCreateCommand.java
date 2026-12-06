package com.sbc.bbx.data.models.dto.request;

import lombok.Data;

@Data
public class AccountCreateCommand {
    private String customerId;
    private String accountType;
}