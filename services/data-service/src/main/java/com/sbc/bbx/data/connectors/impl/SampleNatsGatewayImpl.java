package com.sbc.bbx.data.connectors.impl;

import com.sbc.bbx.data.connectors.SampleNatsGateway;
import io.nats.client.Connection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement NATS Request-Reply messaging (API Service -> Data Service)
 * or NATS Dispatcher subscription (Data Service listening on data.customer.create / data.account.create).
 */
@Component
@RequiredArgsConstructor
public class SampleNatsGatewayImpl implements SampleNatsGateway {

    private final Connection natsConnection;

    @Override
    public Mono<String> sendRequest(String subject, String payload) {
        // TODO: Serialize JSON payload, send NATS request with timeout, and deserialize reply without blocking Netty event loop.
        return Mono.error(new UnsupportedOperationException("TODO: implement NATS gateway"));
    }
}
