package com.sbc.bbx.notif.services;

import com.sbc.bbx.notif.models.dto.request.SampleRequest;
import com.sbc.bbx.notif.models.dto.response.SampleResponse;
import reactor.core.publisher.Mono;

/**
 * TODO: Define reactive service contracts returning Mono<T> or Flux<T>.
 */
public interface SampleService {

    Mono<SampleResponse> process(SampleRequest request);
}
