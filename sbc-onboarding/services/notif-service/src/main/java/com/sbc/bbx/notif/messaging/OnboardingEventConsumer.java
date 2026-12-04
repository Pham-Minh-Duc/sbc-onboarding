package com.sbc.bbx.notif.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * TODO: Implement Kafka event publishing (API Service: CUSTOMER_CREATED / ACCOUNT_OPENED)
 * or @KafkaListener event consumption (Notification Service).
 */
@Component
@RequiredArgsConstructor
public class OnboardingEventConsumer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publishEvent(String topic, String key, String payload) {
        // TODO: Publish domain event asynchronously and handle completion/errors cleanly.
        throw new UnsupportedOperationException("TODO: implement Kafka messaging");
    }
}
