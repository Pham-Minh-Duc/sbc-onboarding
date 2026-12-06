package com.sbc.bbx.data.repositories;

import com.sbc.bbx.data.models.entity.TransactionLogEntity;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface TransactionLogR2dbcRepository
        extends ReactiveCrudRepository<TransactionLogEntity, UUID> {
}