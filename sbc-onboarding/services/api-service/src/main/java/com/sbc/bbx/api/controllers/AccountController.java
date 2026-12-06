package com.sbc.bbx.api.controllers;

import com.sbc.bbx.api.models.dto.request.CreateAccountRequest;
import com.sbc.bbx.api.models.dto.response.AccountResponse;
import com.sbc.bbx.api.services.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public Mono<ResponseEntity<AccountResponse>> create(
            @Valid @RequestBody CreateAccountRequest request) {
        return accountService.createAccount(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }
}