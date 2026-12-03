package com.sbc.bbx.data.services;

import com.sbc.bbx.data.models.dto.request.CustomerCreateCommand;
import com.sbc.bbx.data.models.dto.response.CustomerCreatedReply;
import reactor.core.publisher.Mono;

/**
 * TODO: Define reactive service contracts returning Mono<T> or Flux<T>.
 */
public interface SampleService {

    Mono<CustomerCreatedReply> process(CustomerCreateCommand request);
}
