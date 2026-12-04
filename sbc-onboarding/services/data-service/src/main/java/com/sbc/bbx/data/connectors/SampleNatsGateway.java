package com.sbc.bbx.data.connectors;

import reactor.core.publisher.Mono;

/**
 * TODO: Outbound NATS Request-Reply gateway contract (or inbound dispatcher contract).
 */
public interface SampleNatsGateway {

    Mono<String> sendRequest(String subject, String payload);
}
