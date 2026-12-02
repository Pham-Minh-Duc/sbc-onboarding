package com.sbc.bbx.data.configurations.nats;

import lombok.Data;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties("nats")
@ConditionalOnProperty(prefix = "nats", name = "enabled", havingValue = "true")
public class NatsConfigurationProperties {
    /**
     * Nats endpoint url
     */
    private String url;

    private Integer timeout;

    private Integer writeTimeout;

    private Integer readTimeout;

    private Integer pingInterval;

    private Integer maxPingsOut;

    private Integer reconnectWait;

    private Integer maxReconnects;

    private Long reconnectBufferSize;

    private Integer reminderTimeout;
}

