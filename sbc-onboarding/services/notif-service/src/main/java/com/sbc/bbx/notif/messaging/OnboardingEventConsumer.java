package com.sbc.bbx.notif.messaging;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sbc.bbx.notif.constants.AppConstants;
import com.sbc.bbx.notif.models.dto.event.OnboardingEvent;
import com.sbc.bbx.notif.models.entity.NotificationLogDocument;
import com.sbc.bbx.notif.repositories.NotificationLogRepository;
import com.sbc.bbx.notif.services.EmailTemplateRenderer;
import com.sbc.bbx.notif.services.EmailTemplateRenderer.EmailContent;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.owasp.esapi.ESAPI;
import org.owasp.esapi.Logger;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * TODO: Implement Kafka event publishing (API Service: CUSTOMER_CREATED / ACCOUNT_OPENED)
 * or @KafkaListener event consumption (Notification Service).
 */
@Component
@RequiredArgsConstructor
public class OnboardingEventConsumer {

    private static final Logger logger = ESAPI.getLogger(OnboardingEventConsumer.class);

    private final NotificationLogRepository notificationLogRepository;
    private final EmailTemplateRenderer templateRenderer;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = AppConstants.TOPIC_ONBOARDING_EVENTS,
            groupId = "notif-service-group")
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        OnboardingEvent<JsonNode> event;
        try {
            event = objectMapper.readValue(record.value(),
                    new TypeReference<OnboardingEvent<JsonNode>>() { });
        } catch (Exception e) {
            logger.error(Logger.EVENT_FAILURE,
                    "Malformed event, skipped: " + e.getMessage());
            acknowledgment.acknowledge();
            return;
        }

        if (event.getEventId() == null || event.getType() == null) {
            logger.error(Logger.EVENT_FAILURE, "Event missing eventId/type, skipped");
            acknowledgment.acknowledge();
            return;
        }

        notificationLogRepository.existsByEventId(event.getEventId())
                .defaultIfEmpty(false)
                .flatMap(exists -> {
                    if (Boolean.TRUE.equals(exists)) {
                        logger.info(Logger.EVENT_SUCCESS,
                                "Duplicate eventId=" + event.getEventId() + ", skipped");
                        return Mono.empty();
                    }
                    return handle(event, record.key());
                })
                .onErrorResume(DuplicateKeyException.class, error -> {
                    logger.info(Logger.EVENT_SUCCESS,
                            "Duplicate eventId=" + event.getEventId() + " (race), skipped");
                    return Mono.empty();
                })
                .doOnError(error -> logger.error(Logger.EVENT_FAILURE,
                        "Handle event failed eventId=" + event.getEventId()
                                + ": " + error.getMessage()))
                .doFinally(signal -> acknowledgment.acknowledge())
                .subscribe();
    }

    private Mono<Void> handle(OnboardingEvent<JsonNode> event, String customerId) {
        String template = switch (event.getType()) {
            case AppConstants.EVENT_CUSTOMER_CREATED -> AppConstants.TEMPLATE_WELCOME_EMAIL;
            case AppConstants.EVENT_ACCOUNT_OPENED -> AppConstants.TEMPLATE_ACCOUNT_OPENED_EMAIL;
            default -> null;
        };

        if (template == null) {
            logger.info(Logger.EVENT_FAILURE,
                    "Unknown event type=" + event.getType() + ", skipped");
            return Mono.empty();
        }

        try {
            EmailContent content = templateRenderer.render(template, event.getData());
            System.out.println("====== MOCK EMAIL =====");
            System.out.println("To: " + content.recipient());
            System.out.println("Template: " + template);
            System.out.println(content.body());
            System.out.println("=======================");
            return save(event, customerId, template, content.recipient(),
                    AppConstants.STATUS_SENT);
        } catch (RuntimeException e) {
            logger.error(Logger.EVENT_FAILURE,
                    "Render failed eventId=" + event.getEventId() + ": " + e.getMessage());
            return save(event, customerId, template, null, AppConstants.STATUS_FAILED);
        }
    }

    private Mono<Void> save(OnboardingEvent<JsonNode> event, String customerId,
                            String template, String recipient, String status) {
        NotificationLogDocument logDocument = NotificationLogDocument.builder()
                .eventId(event.getEventId())
                .eventType(event.getType())
                .customerId(customerId)
                .template(template)
                .recipient(recipient)
                .status(status)
                .sentAt(Instant.now())
                .build();

        return notificationLogRepository.save(logDocument).then();
    }
}
