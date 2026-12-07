package com.sbc.bbx.api.models.dto.response;
//JSON trả về khi tạo customer
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * TODO: Replace or add *Response classes (SBC naming uses *Response, *Item, *View).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerResponse {

    private String id;
    private String email;
    private String mobile;
    private String fullName;
    private String status;
    private Instant createdAt;
}
