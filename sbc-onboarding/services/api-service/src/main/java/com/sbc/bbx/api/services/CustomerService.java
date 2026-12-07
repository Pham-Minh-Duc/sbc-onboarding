package com.sbc.bbx.api.services;
// interface nghiệp vụ (trả Mono<T>)
import com.sbc.bbx.api.models.dto.request.CreateCustomerRequest;
import com.sbc.bbx.api.models.dto.response.CustomerResponse;
import reactor.core.publisher.Mono;

/**
 * TODO: Define reactive service contracts returning Mono<T> or Flux<T>.
 */
public interface CustomerService {

    Mono<CustomerResponse> createCustomer(CreateCustomerRequest request);
}
