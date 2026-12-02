package com.sbc.bbx.api.datafetchers;

import com.netflix.graphql.dgs.DgsComponent;
import com.netflix.graphql.dgs.DgsQuery;
import com.netflix.graphql.dgs.InputArgument;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement Netflix DGS GraphQL resolvers here.
 * Fast-read pattern: query the MongoDB Read Model directly without calling Data Service over NATS.
 */
@DgsComponent
public class SampleDataFetcher {

    @DgsQuery
    public Mono<String> health(@InputArgument String id) {
        // TODO: Replace with customer(id: ID!) query returning customer profile and accounts from MongoDB.
        return Mono.just("OK");
    }
}
