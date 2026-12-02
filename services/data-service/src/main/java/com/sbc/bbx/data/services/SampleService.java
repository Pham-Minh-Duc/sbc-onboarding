package com.sbc.bbx.data.services;

import com.sbc.bbx.data.models.dto.request.SampleRequest;
import com.sbc.bbx.data.models.dto.response.SampleResponse;
import reactor.core.publisher.Mono;

/**
 * TODO: Define reactive service contracts returning Mono<T> or Flux<T>.
 */
public interface SampleService {

    Mono<SampleResponse> process(SampleRequest request);
}
