package com.sbc.bbx.api.repositories;
//Spring Data Mongo reactive. Cung cấp findById, save, existsByPersonalInfoEmail/Mobile (dùng để pre-check trùng). Trả Mono/Flux (reactive).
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