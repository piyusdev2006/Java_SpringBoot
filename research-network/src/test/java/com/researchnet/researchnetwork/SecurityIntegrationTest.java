package com.researchnet.researchnetwork;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:research-network-security-test",
                "research-network.torrent-file="
        })
class SecurityIntegrationTest {

    @Value("${local.server.port}")
    private int port;

    @Test
    void healthIsPublicButTorrentApiRequiresResearchUserAuthentication()
            throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> health = client.send(
                getRequest("/api/health", null),
                HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> unauthenticated = client.send(
                getRequest("/api/torrent/status", null),
                HttpResponse.BodyHandlers.ofString());
        String basicCredentials = Base64.getEncoder().encodeToString(
                "test-research-user:test-only-password"
                        .getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> authenticated = client.send(
                getRequest("/api/torrent/status", basicCredentials),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, health.statusCode());
        assertEquals(401, unauthenticated.statusCode());
        assertEquals(200, authenticated.statusCode());
    }

    private HttpRequest getRequest(String path, String basicCredentials) {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path))
                .GET();
        if (basicCredentials != null) {
            request.header("Authorization", "Basic " + basicCredentials);
        }
        return request.build();
    }
}