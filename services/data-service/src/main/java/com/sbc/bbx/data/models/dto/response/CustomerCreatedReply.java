package com.sbc.bbx.data.models.dto.response;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerCreatedReply {

    private String id;
    private String email;
    private String mobile;
    private String fullName;
    private Instant createdAt;
}