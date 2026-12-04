package com.sbc.bbx.data.repositories;

import com.sbc.bbx.data.models.entity.CustomerEntity;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface CustomerR2dbcRepository extends ReactiveCrudRepository<CustomerEntity, UUID> {

    Mono<Boolean> existsByEmail(String email);

    Mono<Boolean> existsByMobile(String mobile);
}