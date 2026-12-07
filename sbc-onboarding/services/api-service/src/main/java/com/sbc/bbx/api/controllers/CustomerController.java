package com.sbc.bbx.api.controllers;
//chỉ validate + gọi service, không chứa business logic
import com.sbc.bbx.api.models.dto.request.CreateCustomerRequest;
import com.sbc.bbx.api.models.dto.response.CustomerResponse;
import com.sbc.bbx.api.services.CustomerService;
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
@RequestMapping("/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    public Mono<ResponseEntity<CustomerResponse>> create(@Valid @RequestBody CreateCustomerRequest request) {
        return customerService.createCustomer(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }
}
