package com.sbc.bbx.notif.models.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * TODO: Replace or add *Response classes (SBC naming uses *Response, *Item, *View).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SampleResponse {

    private String id;
    private String status;
}
