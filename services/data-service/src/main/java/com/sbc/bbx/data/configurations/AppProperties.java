package com.sbc.bbx.data.configurations;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * TODO: Bind custom properties from application.yml here.
 * SBC rule: Zero hardcoded defaults in Java; define configuration values in application.yml.
 */
@Data
@ConfigurationProperties(prefix = "data.config")
public class AppProperties {

    private boolean enabled;
}
