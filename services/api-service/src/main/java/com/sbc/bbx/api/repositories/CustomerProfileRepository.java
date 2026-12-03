package com.sbc.bbx.api.repositories;

import com.sbc.bbx.api.models.entity.CustomerProfileDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;

/**
 * TODO: Add reactive MongoDB query methods (e.g. existsByEmailOrMobile).
 */
public interface CustomerProfileRepository extends ReactiveMongoRepository<CustomerProfileDocument, String> {
    Mono<Boolean> existsByPersonalInfoEmail(String email);

    Mono<Boolean> existsByPersonalInfoMobile(String mobile);
}
