package com.sbc.bbx.notif.models.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * TODO: Model MongoDB Read Model (customer_profile) or notification audit log document.
 */
@Data
@Document(collection = "sample_collection")
public class NotificationLogDocument {

    @Id
    private String id;
}
