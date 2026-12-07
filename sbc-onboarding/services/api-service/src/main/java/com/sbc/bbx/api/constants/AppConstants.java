package com.sbc.bbx.api.constants;
//Gom hết "magic string/số": regex mobile, status PASSED, tên collection, subject NATS, header, mã lỗi, topic Kafka onboarding.events, event type, version.
//Tránh rải chuỗi khắp code.
/**
 * TODO: Define domain constants, NATS subject keys, Kafka topic names, and status codes here.
 * Avoid scattering magic strings or magic numbers across services.
 */
public final class AppConstants {
    public static final String MOBILE_REGEX = "^0\\d{9}$";
    public static final String CUSTOMER_STATUS_PASSED = "PASSED";
    public static final String COLLECTION_CUSTOMER_PROFILE = "customer_profile";

    public static final String SUBJECT_CUSTOMER_CREATE = "customer-create";
    public static final String SUBJECT_ACCOUNT_CREATE = "account-create";

    public static final String HEADER_REQUEST_ID = "x-request-id";
    public static final String HEADER_STATUS = "status";
    public static final String HEADER_ERROR_CODE = "error-code";
    public static final String HEADER_ERROR_MESSAGE = "error-message";

    public static final String REPLY_STATUS_SUCCESS = "SUCCESS";
    public static final String REPLY_STATUS_FAILED = "FAILED";

    public static final String ERROR_VALIDATION = "VALIDATION_ERROR";
    public static final String ERROR_DUPLICATE_CUSTOMER = "DUPLICATE_CUSTOMER";
    public static final String ERROR_CUSTOMER_NOT_FOUND = "CUSTOMER_NOT_FOUND";
    public static final String ERROR_IDV_NOT_PASSED = "IDV_NOT_PASSED";
    public static final String ERROR_ACCOUNT_ALREADY_EXISTS = "ACCOUNT_ALREADY_EXISTS";
    public static final String ERROR_DATA_SERVICE = "DATA_SERVICE_ERROR";
    public static final String ERROR_DATA_SERVICE_TIMEOUT = "DATA_SERVICE_TIMEOUT";
    public static final String ERROR_INTERNAL = "INTERNAL_ERROR";

    public static final String TOPIC_ONBOARDING_EVENTS = "onboarding.events";
    public static final String EVENT_CUSTOMER_CREATED = "CUSTOMER_CREATED";
    public static final String EVENT_ACCOUNT_OPENED = "ACCOUNT_OPENED";
    public static final int EVENT_VERSION = 1;

    private AppConstants() {}
}
