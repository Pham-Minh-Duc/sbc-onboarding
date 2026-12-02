package com.sbc.bbx.data.configurations;

import io.nats.client.Connection;
import io.nats.client.Nats;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * TODO: Manage NATS client connection lifecycle cleanly.
 */
@Configuration
public class NatsConfig {

    @Bean(destroyMethod = "close")
    public Connection natsConnection(@Value("${nats.url}") String natsUrl)
            throws IOException, InterruptedException {
        return Nats.connect(natsUrl);
    }
}
