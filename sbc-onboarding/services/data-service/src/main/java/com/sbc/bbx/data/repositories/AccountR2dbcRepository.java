package com.sbc.bbx.data.repositories;

import com.sbc.bbx.data.models.entity.AccountEntity;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface AccountR2dbcRepository extends ReactiveCrudRepository<AccountEntity, UUID> {

    Mono<Boolean> existsByCustomerId(UUID customerId);
}