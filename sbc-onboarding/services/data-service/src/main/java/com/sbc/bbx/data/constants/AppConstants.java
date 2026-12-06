package com.sbc.bbx.data.constants;

public final class AppConstants {

    public static final String SUBJECT_CUSTOMER_CREATE = "customer-create";

    public static final String HEADER_REQUEST_ID = "x-request-id";
    public static final String HEADER_STATUS = "status";
    public static final String HEADER_ERROR_CODE = "error-code";
    public static final String HEADER_ERROR_MESSAGE = "error-message";

    public static final String REPLY_STATUS_SUCCESS = "SUCCESS";
    public static final String REPLY_STATUS_FAILED = "FAILED";

    public static final String ERROR_VALIDATION = "VALIDATION_ERROR";
    public static final String ERROR_DUPLICATE_CUSTOMER = "DUPLICATE_CUSTOMER";
    public static final String ERROR_INTERNAL = "INTERNAL_ERROR";

    public static final String SUBJECT_ACCOUNT_CREATE = "account-create";

    public static final String ERROR_CUSTOMER_NOT_FOUND = "CUSTOMER_NOT_FOUND";
    public static final String ERROR_IDV_NOT_PASSED = "IDV_NOT_PASSED";
    public static final String ERROR_ACCOUNT_ALREADY_EXISTS = "ACCOUNT_ALREADY_EXISTS";

    public static final String ACTION_ACCOUNT_OPENED = "ACCOUNT_OPENED";

    private AppConstants() {
    }
}