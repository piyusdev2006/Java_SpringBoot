package com.researchnet.researchnetwork.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that runtime settings are externalized into environment-specific
 * configuration files (dev / prod / base) rather than being hardcoded in a
 * single base properties file.
 */
class EnvironmentConfigurationTest {

    @Test
    void basePropertiesContainsCommonSettings() throws IOException {
        Properties props = loadProperties("application.properties");
        assertEquals("org.h2.Driver", props.getProperty("spring.datasource.driver-class-name"));
        // Base properties intentionally do not set datasource username/password
        // (those come from profile-specific config or environment variables)
        assertEquals("update", props.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("false", props.getProperty("spring.jpa.open-in-view"));
        String usernameProp = props.getProperty("research-network.security.username");
        String passwordProp = props.getProperty("research-network.security.password");
        assertTrue(usernameProp.startsWith("${") && usernameProp.contains("RESEARCH_NETWORK_USERNAME"));
        assertTrue(passwordProp.startsWith("${") && passwordProp.contains("RESEARCH_NETWORK_PASSWORD"));
    }

    @Test
    void devPropertiesContainsDevelopmentSettings() throws IOException {
        Properties props = loadProperties("application-dev.properties");
        assertEquals("./research-downloads", props.getProperty("research-network.download-dir"));
        assertEquals("./gen_signed_20190709_archive.torrent", props.getProperty("research-network.torrent-file"));
        assertEquals("jdbc:h2:file:./data/research-network-db", props.getProperty("spring.datasource.url"));
        assertEquals("org.h2.Driver", props.getProperty("spring.datasource.driver-class-name"));
        assertEquals("sa", props.getProperty("spring.datasource.username"));
        assertEquals("update", props.getProperty("spring.jpa.hibernate.ddl-auto"));
    }

    @Test
    void prodPropertiesContainsProductionSettings() throws IOException {
        Properties props = loadProperties("application-prod.properties");
        String downloadDir = props.getProperty("research-network.download-dir");
        assertTrue(downloadDir.startsWith("${") && downloadDir.contains("RESEARCH_NETWORK_DOWNLOAD_DIR"));
        assertEquals("validate", props.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("org.h2.Driver", props.getProperty("spring.datasource.driver-class-name"));
        String dbUser = props.getProperty("spring.datasource.username");
        assertTrue(dbUser.startsWith("${") && dbUser.contains("RESEARCH_NETWORK_DB_USERNAME"));
        assertEquals("false", props.getProperty("spring.jpa.open-in-view"));
        String dbUrl = props.getProperty("spring.datasource.url");
        assertTrue(dbUrl.startsWith("${") && dbUrl.contains("RESEARCH_NETWORK_DB_URL"));
    }

    @Test
    void devAndProdHaveDifferentDownloadDirs() throws IOException {
        Properties dev = loadProperties("application-dev.properties");
        Properties prod = loadProperties("application-prod.properties");
        assertNotEquals(dev.getProperty("research-network.download-dir"),
                prod.getProperty("research-network.download-dir"));
    }

    @Test
    void prodUsesValidateNotUpdate() throws IOException {
        Properties prod = loadProperties("application-prod.properties");
        assertEquals("validate", prod.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertNotEquals("update", prod.getProperty("spring.jpa.hibernate.ddl-auto"));
    }

    private Properties loadProperties(String fileName) throws IOException {
        Properties props = new Properties();
        try (InputStream is = Files.newInputStream(Path.of("src/main/resources", fileName))) {
            props.load(is);
        }
        return props;
    }
}
