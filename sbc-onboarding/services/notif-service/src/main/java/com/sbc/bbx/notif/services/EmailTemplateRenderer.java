package com.sbc.bbx.notif.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.sbc.bbx.notif.constants.AppConstants;
import org.springframework.stereotype.Component;

@Component
public class EmailTemplateRenderer {

    public EmailContent render(String template, JsonNode data) {
        return switch (template) {
            case AppConstants.TEMPLATE_WELCOME_EMAIL -> {
                String email = required(data, "email");
                String fullName = required(data, "fullName");
                yield new EmailContent(email,
                        "Hi " + fullName + ",\nWelcome to SBC Onboarding!\n"
                                + "Your customer profile has been created.");
            }
            case AppConstants.TEMPLATE_ACCOUNT_OPENED_EMAIL -> {
                String email = required(data, "email");
                String fullName = required(data, "fullName");
                String accountNum = required(data, "accountNum");
                yield new EmailContent(email,
                        "Hi " + fullName + ",\nYour account " + accountNum
                                + " has been opened successfully.");
            }
            default -> throw new IllegalArgumentException("Unknown template: " + template);
        };
    }

    private String required(JsonNode data, String field) {
        JsonNode value = data == null ? null : data.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new IllegalStateException("Missing event data field: " + field);
        }
        return value.asText();
    }

    public record EmailContent(String recipient, String body) {
    }
}