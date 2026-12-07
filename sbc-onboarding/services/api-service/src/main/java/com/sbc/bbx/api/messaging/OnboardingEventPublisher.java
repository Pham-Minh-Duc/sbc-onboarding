package com.sbc.bbx.api.messaging;
//Gửi sự kiện lên Kafka topic onboarding.events.
// Đóng gói OnboardingEvent (eventId/type/occurredAt/version/data), key = customerId.
// Nếu publish lỗi thì chỉ log ERROR, không làm fail request.
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbc.bbx.api.constants.AppConstants;
import com.sbc.bbx.api.models.dto.event.OnboardingEvent;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OnboardingEventPublisher {

    private static final Logger logger = ESAPI.getLogger(OnboardingEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publish(String type, String key, Object data) {
        OnboardingEvent<Object> event = OnboardingEvent.<Object>builder()
                .eventId(UUID.randomUUID().toString())
                .type(type)
                .occurredAt(Instant.now())
                .version(AppConstants.EVENT_VERSION)
                .data(data)
                .build();

        final String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            logger.error(Logger.EVENT_FAILURE,
                    "Cannot serialize event type=" + type + ": " + e.getMessage());
            return;
        }

        kafkaTemplate.send(AppConstants.TOPIC_ONBOARDING_EVENTS, key, payload)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        logger.error(Logger.EVENT_FAILURE,
                                "Kafka publish failed eventId=" + event.getEventId()
                                        + " type=" + type + ": " + error.getMessage());
                    } else {
                        logger.info(Logger.EVENT_SUCCESS,
                                "Kafka published eventId=" + event.getEventId()
                                        + " type=" + type + " partition="
                                        + result.getRecordMetadata().partition());
                    }
                });
    }
}