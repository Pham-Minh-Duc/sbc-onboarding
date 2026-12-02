package com.sbc.bbx.api.controllers;

import com.sbc.bbx.api.models.dto.request.SampleRequest;
import com.sbc.bbx.api.models.dto.response.SampleResponse;
import com.sbc.bbx.api.services.SampleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * TODO: HTTP boundary only — validate input with @Valid, delegate to Service, and map HTTP status.
 * Do NOT put business logic or repository calls in Controllers.
 */
@RestController
@RequestMapping("/api/v1/samples")
@RequiredArgsConstructor
public class SampleController {

    private final SampleService sampleService;

    @PostMapping
    public Mono<ResponseEntity<SampleResponse>> handleRequest(@Valid @RequestBody SampleRequest request) {
        // TODO: Rename endpoints and DTOs per challenge spec (e.g., POST /customers, POST /accounts).
        return sampleService.process(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }
}
