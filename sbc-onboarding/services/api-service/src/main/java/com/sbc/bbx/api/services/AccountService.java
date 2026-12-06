package com.sbc.bbx.api.services;

import com.sbc.bbx.api.models.dto.request.CreateAccountRequest;
import com.sbc.bbx.api.models.dto.response.AccountResponse;
import reactor.core.publisher.Mono;

public interface AccountService {
    Mono<AccountResponse> createAccount(CreateAccountRequest request);
}