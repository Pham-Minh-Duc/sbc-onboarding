package com.sbc.bbx.notif.models.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * TODO: Model MongoDB Read Model (customer_profile) or notification audit log document.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notification_logs")
public class NotificationLogDocument {

    @Id
    private String id;
    private String eventId;
    private String eventType;
    private String customerId;
    private String template;
    private String recipient;
    private String status;
    private Instant sentAt;
}
