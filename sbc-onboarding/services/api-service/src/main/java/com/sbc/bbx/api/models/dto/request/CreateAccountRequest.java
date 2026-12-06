package com.sbc.bbx.api.models.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CreateAccountRequest {

    @NotBlank(message = "customerId must not be blank")
    private String customerId;

    @NotBlank(message = "accountType must not be blank")
    @Pattern(regexp = "SAVINGS|CURRENT", message = "accountType must be SAVINGS or CURRENT")
    private String accountType;
}