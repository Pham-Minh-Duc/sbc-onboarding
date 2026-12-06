package com.sbc.bbx.api.connectors;

import com.sbc.bbx.api.models.dto.request.CreateAccountRequest;
import com.sbc.bbx.api.models.dto.request.CreateCustomerRequest;
import com.sbc.bbx.api.models.dto.response.AccountCreatedReply;
import com.sbc.bbx.api.models.dto.response.CustomerCreatedReply;
import reactor.core.publisher.Mono;

/**
 * TODO: Outbound NATS Request-Reply gateway contract (or inbound dispatcher contract).
 */
public interface DataServiceGateway {

//    Mono<String> sendRequest(String subject, String payload);
    Mono<CustomerCreatedReply> createCustomer(CreateCustomerRequest request);
    Mono<AccountCreatedReply> createAccount(CreateAccountRequest request);
}
