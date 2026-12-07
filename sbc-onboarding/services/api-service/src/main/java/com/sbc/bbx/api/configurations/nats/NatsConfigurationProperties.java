package com.sbc.bbx.api.configurations.nats;
//Bind nhóm config nats.* trong application.yml thành object (url, timeout, subjects, queueGroup, requestTimeoutMs...)
import lombok.Data;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.Map;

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
    private Map<String, String> subjects;
    private String queueGroup;
    private Long requestTimeoutMs;
}

