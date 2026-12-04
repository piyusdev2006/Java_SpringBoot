package com.researchnet.researchnetwork.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Validates that all required production database credentials are present
 * before the application starts. Only active when the {@code prod} profile
 * is enabled.
 * <p>
 * Required environment variables:
 * <ul>
 *   <li>{@code RESEARCH_NETWORK_DB_URL}</li>
 *   <li>{@code RESEARCH_NETWORK_DB_USERNAME}</li>
 *   <li>{@code RESEARCH_NETWORK_DB_PASSWORD}</li>
 * </ul>
 */
@Component
@Profile("prod")
public class ProductionDatabaseValidator {

    private static final Logger logger =
            LoggerFactory.getLogger(ProductionDatabaseValidator.class);

    @Value("${RESEARCH_NETWORK_DB_URL:}")
    private String dbUrl;

    @Value("${RESEARCH_NETWORK_DB_USERNAME:}")
    private String dbUsername;

    @Value("${RESEARCH_NETWORK_DB_PASSWORD:}")
    private String dbPassword;

    @PostConstruct
    public void validateProductionDatabaseCredentials() {
        StringBuilder missing = new StringBuilder();

        if (Objects.isNull(dbUrl) || dbUrl.isBlank()) {
            missing.append("RESEARCH_NETWORK_DB_URL");
        }
        if (Objects.isNull(dbUsername) || dbUsername.isBlank()) {
            if (missing.length() > 0) {
                missing.append(", ");
            }
            missing.append("RESEARCH_NETWORK_DB_USERNAME");
        }
        if (Objects.isNull(dbPassword) || dbPassword.isBlank()) {
            if (missing.length() > 0) {
                missing.append(", ");
            }
            missing.append("RESEARCH_NETWORK_DB_PASSWORD");
        }

        if (missing.length() > 0) {
            throw new IllegalStateException(
                    "Production database credentials are required but the following "
                            + "environment variables are missing or blank: " + missing
            );
        }

        logger.info(
                "Production database configured: url={}, username={}",
                maskUrl(dbUrl),
                dbUsername
        );
    }

    String maskUrl(String url) {
        // Mask credentials in the JDBC URL for safe logging
        if (url == null || url.isBlank()) {
            return "";
        }
        int authStart = url.indexOf("://");
        if (authStart < 0) {
            return url;
        }
        int authEnd = url.indexOf("@", authStart);
        if (authEnd < 0) {
            return url;
        }
        return url.substring(0, authStart + 3) + "***:***@" + url.substring(authEnd + 1);
    }
}