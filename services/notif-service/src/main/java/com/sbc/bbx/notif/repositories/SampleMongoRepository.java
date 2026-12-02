package com.sbc.bbx.notif.repositories;

import com.sbc.bbx.notif.models.entity.SampleDocument;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

/**
 * TODO: Add reactive MongoDB query methods (e.g. existsByEmailOrMobile).
 */
public interface SampleMongoRepository extends ReactiveMongoRepository<SampleDocument, String> {
}
