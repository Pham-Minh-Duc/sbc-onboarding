package com.sbc.bbx.notif.models.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * TODO: Replace or add *Request classes (SBC naming uses *Request, never *RequestDTO).
 * Keep each DTO in its own top-level file (no static inner classes).
 */
@Data
public class SampleRequest {

    @NotBlank(message = "id must not be blank")
    private String id;
}
