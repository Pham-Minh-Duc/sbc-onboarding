package com.sbc.bbx.data.repositories;

import com.sbc.bbx.data.models.entity.SampleEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;

/**
 * TODO: Define reactive SQL queries via R2DBC.
 */
public interface SampleR2dbcRepository extends ReactiveCrudRepository<SampleEntity, String> {
}
