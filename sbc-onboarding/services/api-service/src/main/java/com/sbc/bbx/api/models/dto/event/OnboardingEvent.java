package com.sbc.bbx.api.models.dto.event;
// envelope chung của Kafka event
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OnboardingEvent<T> {

    private String eventId;
    private String type;
    private Instant occurredAt;
    private int version;
    private T data;
}