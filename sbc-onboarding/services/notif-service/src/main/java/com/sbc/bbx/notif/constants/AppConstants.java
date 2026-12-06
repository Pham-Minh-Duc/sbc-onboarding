package com.sbc.bbx.notif.constants;

/**
 * TODO: Define domain constants, NATS subject keys, Kafka topic names, and status codes here.
 * Avoid scattering magic strings or magic numbers across services.
 */
public final class AppConstants {
    public static final String TOPIC_ONBOARDING_EVENTS = "onboarding.events";

    public static final String EVENT_CUSTOMER_CREATED = "CUSTOMER_CREATED";
    public static final String EVENT_ACCOUNT_OPENED = "ACCOUNT_OPENED";

    public static final String TEMPLATE_WELCOME_EMAIL = "WELCOME_EMAIL";
    public static final String TEMPLATE_ACCOUNT_OPENED_EMAIL = "ACCOUNT_OPENED_EMAIL";

    public static final String STATUS_SENT = "SENT";
    public static final String STATUS_FAILED = "FAILED";

    private AppConstants() {
    }
}
