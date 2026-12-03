package com.sbc.bbx.data.services.impl;

import com.sbc.bbx.data.models.dto.request.CustomerCreateCommand;
import com.sbc.bbx.data.models.dto.response.CustomerCreatedReply;
import com.sbc.bbx.data.services.SampleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement business logic, domain validations, and reactive orchestration here.
 * SBC rules:
 * - Never call .block() inside a reactive pipeline.
 * - Avoid nested flatMap blocks; extract small helper methods and use method references.
 */
@Service
@RequiredArgsConstructor
public class SampleServiceImpl implements SampleService {

    @Override
    public Mono<CustomerCreatedReply> process(CustomerCreateCommand request) {
        // TODO: Implement step-by-step flow according to the sequence diagram.
        return Mono.error(new UnsupportedOperationException("TODO: implement service business logic"));
    }
}
