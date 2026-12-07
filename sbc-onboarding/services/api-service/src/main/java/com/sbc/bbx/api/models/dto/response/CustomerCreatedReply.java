package com.sbc.bbx.api.models.dto.response;
//dữ liệu data-service trả về qua NATS (không phải HTTP).
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CustomerCreatedReply {
    private String id;
    private String email;
    private String mobile;
    private String fullName;
    private Instant createdAt;
}
