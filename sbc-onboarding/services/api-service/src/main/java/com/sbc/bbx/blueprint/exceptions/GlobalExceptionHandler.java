package com.sbc.bbx.blueprint.exceptions;

import com.sbc.bbx.api.exceptions.BusinessException;
import com.sbc.bbx.blueprint.models.ApiErrorDetail;
import com.sbc.bbx.blueprint.models.ApiErrorResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestControllerAdvice
//"bắt" mọi exception và trả JSON lỗi chuẩn ApiErrorResponse. Xử lý:
//BusinessException → status tương ứng (409/422...).
//DuplicateKeyException → 409.
//WebExchangeBindException → 400 VALIDATION_ERROR kèm details.
//ResponseStatusException → 404 RESOURCE_NOT_FOUND.
//Lấy x-request-id (hoặc tự sinh) làm traceId.
public class GlobalExceptionHandler {

    private static final String HEADER_REQUEST_ID = "x-request-id";

    @ExceptionHandler(BusinessException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleBusinessException(
            BusinessException ex, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.status(ex.getStatus())
                .body(build(ex.getErrorCode(), ex.getMessage(), ex.getDetails(), exchange)));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleDuplicateKey(
            DuplicateKeyException ex, ServerWebExchange exchange) {
        return Mono.just(ResponseEntity.status(HttpStatus.CONFLICT)
                .body(build("DUPLICATE_CUSTOMER", "Customer already exists", List.of(), exchange)));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleValidationException(
            WebExchangeBindException ex, ServerWebExchange exchange) {
        List<ApiErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiErrorDetail(
                        error.getField(),
                        error.getRejectedValue() == null
                                ? null
                                : String.valueOf(error.getRejectedValue())))
                .toList();
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(build("VALIDATION_ERROR", "Request validation failed", details, exchange)));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public Mono<ResponseEntity<ApiErrorResponse>> handleResponseStatusException(
            ResponseStatusException ex, ServerWebExchange exchange) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        String code = status == HttpStatus.NOT_FOUND ? "RESOURCE_NOT_FOUND" : "INTERNAL_ERROR";
        String message = status == HttpStatus.NOT_FOUND
                ? "Resource not found"
                : ex.getReason();
        return Mono.just(ResponseEntity.status(ex.getStatusCode())
                .body(build(code, message, List.of(), exchange)));
    }

    private ApiErrorResponse build(
            String code, String message, List<ApiErrorDetail> details, ServerWebExchange exchange) {
        String traceId = exchange.getRequest().getHeaders().getFirst(HEADER_REQUEST_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        return ApiErrorResponse.builder()
                .code(code)
                .message(message)
                .traceId(traceId)
                .timestamp(Instant.now())
                .details(details)
                .build();
    }
}