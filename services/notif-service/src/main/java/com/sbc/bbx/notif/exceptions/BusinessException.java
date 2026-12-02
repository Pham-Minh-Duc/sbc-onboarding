package com.sbc.bbx.notif.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * TODO: Create dedicated semantic exception subclasses per error case
 * (e.g. DuplicateCustomerException -> 409, IneligibleAccountException -> 422).
 */
@Getter
public class BusinessException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    public BusinessException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }
}
