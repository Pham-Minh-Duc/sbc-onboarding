package com.sbc.bbx.data.configurations.nats;

import java.util.Map;
import lombok.Data;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties("nats")
@ConditionalOnProperty(prefix = "nats", name = "enabled", havingValue = "true")
public class NatsConfigurationProperties {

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
    private Map<String, String> subjects;
    private String queueGroup;
    private Long requestTimeoutMs = 5000L;
}