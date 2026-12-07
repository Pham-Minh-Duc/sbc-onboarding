package com.sbc.bbx.blueprint.models;
//shape lỗi chuẩn: code, message, traceId, timestamp, details
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiErrorResponse {

    private String code;
    private String message;
    private String traceId;
    private Instant timestamp;
    private List<ApiErrorDetail> details;
}