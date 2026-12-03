package com.staysphere.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authentication and role-based authorization against the running API.
 * The dev profile is used only to provide an in-memory Oracle-compatible database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SecurityAndAccessIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private ResponseEntity<String> call(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }

    private String login(String username, String password) throws Exception {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", username, "password", password));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody()).get("token").asText();
    }

    @Test
    void loginReturnsTokenAndNeverExposesPasswordHash() throws Exception {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "admin", "password", "StaySphere@123"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode body = objectMapper.readTree(response.getBody());
        assertThat(body.get("token").asText()).isNotBlank();
        assertThat(body.get("refreshToken").asText()).isNotBlank();
        assertThat(body.get("user").get("username").asText()).isEqualTo("admin");
        assertThat(body.get("user").has("passwordHash")).isFalse();
        assertThat(response.getBody()).doesNotContain("passwordHash");
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        // MockMvc is used here because HttpURLConnection cannot read an error body
        // on a streaming POST that receives a 401 (HttpRetryException).
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", "admin", "password", "definitely-not-the-password"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousRequestsAreRejected() {
        assertThat(call(HttpMethod.GET, "/api/dashboard/admin", null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET, "/api/guests", null, null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void receptionCanReadGuestsButNotAdministration() throws Exception {
        String token = login("reception", "StaySphere@123");

        assertThat(call(HttpMethod.GET, "/api/guests?size=1", token, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/users", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/reports/revenue", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET, "/api/audit-logs", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        // Room master data is administrator-only; reception may read the board.
        assertThat(call(HttpMethod.POST, "/api/rooms", token, Map.of(
                "roomNumber", "999", "roomTypeId", 1, "floorNumber", 9,
                "maxCapacity", 2, "tariff", 1000)).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.PUT, "/api/rooms/1", token, Map.of(
                "roomNumber", "101", "roomTypeId", 1, "floorNumber", 1,
                "maxCapacity", 2, "tariff", 3500)).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void housekeepingCannotReadBillingOrApprovePurchases() throws Exception {
        String token = login("housekeeping", "StaySphere@123");

        assertThat(call(HttpMethod.GET, "/api/housekeeping/tasks?size=1", token, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET, "/api/bills", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST, "/api/purchase-orders/1/approve", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void purchaseCannotApprovePurchaseOrders() throws Exception {
        String token = login("purchase", "StaySphere@123");

        assertThat(call(HttpMethod.GET, "/api/amenities?size=1", token, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST, "/api/purchase-orders/1/approve", token, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminDashboardIsAvailableToAdminOnly() throws Exception {
        String admin = login("admin", "StaySphere@123");
        assertThat(call(HttpMethod.GET, "/api/dashboard/admin", admin, null).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        String purchase = login("purchase", "StaySphere@123");
        assertThat(call(HttpMethod.GET, "/api/dashboard/admin", purchase, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
