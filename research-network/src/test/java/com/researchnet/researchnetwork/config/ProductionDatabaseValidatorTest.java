package com.researchnet.researchnetwork.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.PropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that {@link ProductionDatabaseValidator} correctly validates that all
 * required production database credentials are present and throws when any
 * are missing.
 */
@ExtendWith(MockitoExtension.class)
class ProductionDatabaseValidatorTest {

    @Test
    void passesWhenAllCredentialsArePresent() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "jdbc:h2:file:./data/prod-db");
        ReflectionTestUtils.setField(validator, "dbUsername", "prod-user");
        ReflectionTestUtils.setField(validator, "dbPassword", "prod-password");

        assertDoesNotThrow(validator::validateProductionDatabaseCredentials);
    }

    @Test
    void throwsWhenDbUrlIsMissing() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "");
        ReflectionTestUtils.setField(validator, "dbUsername", "prod-user");
        ReflectionTestUtils.setField(validator, "dbPassword", "prod-password");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                validator::validateProductionDatabaseCredentials
        );
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_URL"));
    }

    @Test
    void throwsWhenDbUsernameIsMissing() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "jdbc:h2:file:./data/prod-db");
        ReflectionTestUtils.setField(validator, "dbUsername", "");
        ReflectionTestUtils.setField(validator, "dbPassword", "prod-password");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                validator::validateProductionDatabaseCredentials
        );
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_USERNAME"));
    }

    @Test
    void throwsWhenDbPasswordIsMissing() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "jdbc:h2:file:./data/prod-db");
        ReflectionTestUtils.setField(validator, "dbUsername", "prod-user");
        ReflectionTestUtils.setField(validator, "dbPassword", "");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                validator::validateProductionDatabaseCredentials
        );
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_PASSWORD"));
    }

    @Test
    void throwsWhenAllCredentialsAreMissing() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        ReflectionTestUtils.setField(validator, "dbUrl", "");
        ReflectionTestUtils.setField(validator, "dbUsername", "");
        ReflectionTestUtils.setField(validator, "dbPassword", "");

        IllegalStateException ex = assertThrows(
                IllegalStateException.class,
                validator::validateProductionDatabaseCredentials
        );
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_URL"));
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_USERNAME"));
        assertTrue(ex.getMessage().contains("RESEARCH_NETWORK_DB_PASSWORD"));
    }

    @Test
    void maskUrlHidesCredentials() {
        ProductionDatabaseValidator validator = new ProductionDatabaseValidator();
        String masked = ReflectionTestUtils.invokeMethod(
                validator, "maskUrl", "jdbc:h2:tcp://user:pass@localhost:9092/mem:db"
        );
        assertEquals("jdbc:h2:tcp://***:***@localhost:9092/mem:db", masked);
    }
}