package com.sbc.bbx.api.exceptions;

import com.sbc.bbx.blueprint.models.ApiErrorDetail;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * TODO: Create dedicated semantic exception subclasses per error case
 * (e.g. DuplicateCustomerException -> 409, IneligibleAccountException -> 422).
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;
    private final List<ApiErrorDetail> details;

    public BusinessException(String errorCode, String message, HttpStatus status) {
        this(errorCode, message, status, List.of());
    }

    public BusinessException(
            String errorCode, String message, HttpStatus status, List<ApiErrorDetail> details) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
        this.details = details;
    }
}
