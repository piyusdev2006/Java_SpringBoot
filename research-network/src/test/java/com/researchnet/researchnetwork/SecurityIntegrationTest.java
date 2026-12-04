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
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:research-network-security-test",
                "research-network.torrent-file=",
                "research-network.security.rate-limit.max-submissions-per-window=2",
                "research-network.security.users[second-test-user]=second-test-password"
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
        String secondCredentials = Base64.getEncoder().encodeToString(
                "second-test-user:second-test-password"
                        .getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> secondUserStatus = client.send(
                getRequest("/api/torrent/status", secondCredentials),
                HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> firstSubmission = client.send(
                postSubmission(basicCredentials),
                HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> secondSubmission = client.send(
                postSubmission(basicCredentials),
                HttpResponse.BodyHandlers.ofString());
        HttpResponse<String> rateLimitedSubmission = client.send(
                postSubmission(basicCredentials),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, health.statusCode());
        assertEquals(401, unauthenticated.statusCode());
        assertEquals(200, authenticated.statusCode());
        assertEquals(200, secondUserStatus.statusCode());
        assertEquals(400, firstSubmission.statusCode());
        assertEquals(400, secondSubmission.statusCode());
        assertEquals(429, rateLimitedSubmission.statusCode());
        assertTrue(rateLimitedSubmission.headers()
                .firstValue("Content-Type")
                .orElseThrow()
                .contains("application/json"));
        assertTrue(rateLimitedSubmission.headers()
                .firstValue("Retry-After")
                .isPresent());
        assertTrue(rateLimitedSubmission.body()
                .contains("Torrent submission limit exceeded"));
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

        private HttpRequest postSubmission(String basicCredentials) {
                return HttpRequest.newBuilder()
                                .uri(URI.create("http://localhost:" + port + "/api/torrents"))
                                .header("Authorization", "Basic " + basicCredentials)
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString(
                                                "{\"magnetLink\":\" \"}"))
                                .build();
        }
}