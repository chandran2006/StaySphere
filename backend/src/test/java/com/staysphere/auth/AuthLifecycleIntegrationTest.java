package com.staysphere.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Staff registration, approval, role administration and password reset.
 *
 * <p>Runs against the in-memory MongoDB wire-protocol server with the seeded demo
 * data, so the four demo accounts are present exactly as in the real database.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class AuthLifecycleIntegrationTest {

    private static final String DEMO_PASSWORD = "StaySphere@123";
    private static final String NEW_PASSWORD = "NewStaffPass1";

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ---------------------------------------------------------------- helpers

    private ResponseEntity<String> call(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }

    private JsonNode body(ResponseEntity<String> response) throws Exception {
        return objectMapper.readTree(response.getBody());
    }

    /**
     * TestRestTemplate uses HttpURLConnection, which rejects PATCH, so the PATCH
     * endpoints are exercised through MockMvc against the same running server.
     */
    private MvcResult patchWith(String path, String token, Object body) throws Exception {
        return mockMvc.perform(patch(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body == null ? "" : objectMapper.writeValueAsString(body)))
                .andReturn();
    }

    private JsonNode patchJson(String path, String token, Object body) throws Exception {
        MvcResult result = patchWith(path, token, body);
        assertThat(result.getResponse().getStatus()).isEqualTo(HttpStatus.OK.value());
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String tokenFor(String username, String password) {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", username, "password", password));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        try {
            return body(response).get("token").asText();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String uniqueUsername(String prefix) {
        return prefix + "." + Long.toString(System.nanoTime(), 36);
    }

    private Map<String, Object> signupPayload(String username, String role) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("fullName", "Test Applicant");
        payload.put("username", username);
        payload.put("email", username + "@example.com");
        payload.put("phone", "9845001234");
        payload.put("password", NEW_PASSWORD);
        payload.put("confirmPassword", NEW_PASSWORD);
        payload.put("requestedRole", role);
        return payload;
    }

    private JsonNode signup(String username, String role) throws Exception {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/signup", null,
                signupPayload(username, role));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return body(response);
    }

    // ----------------------------------------------------------- registration

    @Test
    void signupCreatesPendingAccountThatCannotLoginUntilApproved() throws Exception {
        String username = uniqueUsername("pending");
        JsonNode created = signup(username, "RECEPTION");

        assertThat(created.get("accountStatus").asText()).isEqualTo("PENDING");
        assertThat(created.get("active").asBoolean()).isFalse();
        assertThat(created.toString()).doesNotContain("passwordHash");

        // Correct credentials, but the account is not approved yet.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", NEW_PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString())
                        .containsIgnoringCase("awaiting administrator approval"));

        String admin = tokenFor("admin", DEMO_PASSWORD);
        ResponseEntity<String> pendingList = call(HttpMethod.GET,
                "/api/admin/users/pending?size=100", admin, null);
        assertThat(pendingList.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pendingList.getBody()).contains(username);

        long id = created.get("id").asLong();
        JsonNode approved = patchJson("/api/admin/users/" + id + "/approve", admin, null);
        assertThat(approved.get("accountStatus").asText()).isEqualTo("ACTIVE");

        String token = tokenFor(username, NEW_PASSWORD);
        assertThat(token).isNotBlank();

        ResponseEntity<String> me = call(HttpMethod.GET, "/api/auth/me", token, null);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(body(me).get("roles").get(0).asText()).isEqualTo("RECEPTION");
    }

    @Test
    void rejectedRegistrationCannotSignIn() throws Exception {
        String username = uniqueUsername("rejected");
        long id = signup(username, "HOUSEKEEPING").get("id").asLong();
        String admin = tokenFor("admin", DEMO_PASSWORD);

        JsonNode rejected = patchJson("/api/admin/users/" + id + "/reject", admin, null);
        assertThat(rejected.get("accountStatus").asText()).isEqualTo("REJECTED");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", NEW_PASSWORD))))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString())
                        .containsIgnoringCase("rejected"));
    }

    @Test
    void publicSignupCannotRequestAdminRole() throws Exception {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/signup", null,
                signupPayload(uniqueUsername("sneaky"), "ADMIN"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsIgnoringCase("administrator");
    }

    @Test
    void duplicateUsernameAndEmailAreRejected() throws Exception {
        String username = uniqueUsername("dupe");
        signup(username, "PURCHASE");

        ResponseEntity<String> sameUsername = call(HttpMethod.POST, "/api/auth/signup", null,
                signupPayload(username, "PURCHASE"));
        assertThat(sameUsername.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(sameUsername.getBody()).containsIgnoringCase("username already exists");

        Map<String, Object> otherUsernameSameEmail = signupPayload(uniqueUsername("dupe2"), "PURCHASE");
        otherUsernameSameEmail.put("email", username + "@example.com");
        ResponseEntity<String> sameEmail = call(HttpMethod.POST, "/api/auth/signup", null,
                otherUsernameSameEmail);
        assertThat(sameEmail.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(sameEmail.getBody()).containsIgnoringCase("email already registered");
    }

    @Test
    void weakPasswordAndMismatchAreRejected() throws Exception {
        Map<String, Object> weak = signupPayload(uniqueUsername("weak"), "RECEPTION");
        weak.put("password", "password");
        weak.put("confirmPassword", "password");
        ResponseEntity<String> weakResponse = call(HttpMethod.POST, "/api/auth/signup", null, weak);
        assertThat(weakResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(weakResponse.getBody()).containsIgnoringCase("upper case");

        Map<String, Object> mismatch = signupPayload(uniqueUsername("mismatch"), "RECEPTION");
        mismatch.put("confirmPassword", "DifferentPass1");
        ResponseEntity<String> mismatchResponse = call(HttpMethod.POST, "/api/auth/signup", null, mismatch);
        assertThat(mismatchResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(mismatchResponse.getBody()).containsIgnoringCase("do not match");
    }

    // ------------------------------------------------------------- sign-in

    @Test
    void loginAcceptsUsernameOrEmail() throws Exception {
        ResponseEntity<String> byEmail = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "admin@staysphere.local", "password", DEMO_PASSWORD));

        assertThat(byEmail.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(body(byEmail).get("user").get("username").asText()).isEqualTo("admin");
        assertThat(byEmail.getBody()).doesNotContain("passwordHash");
    }

    @Test
    void unknownUsernameIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", uniqueUsername("ghost"), "password", DEMO_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedFailuresAreThrottled() throws Exception {
        String identifier = uniqueUsername("bruteforce");
        String payload = objectMapper.writeValueAsString(
                Map.of("username", identifier, "password", "WrongPass1"));

        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isTooManyRequests());
    }

    // -------------------------------------------------------- authorisation

    @Test
    void approvalEndpointsAreAdminOnly() throws Exception {
        String reception = tokenFor("reception", DEMO_PASSWORD);
        assertThat(call(HttpMethod.GET, "/api/admin/users/pending", reception, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);

        mockMvc.perform(patch("/api/admin/users/1/approve")
                        .header("Authorization", "Bearer " + reception))
                .andExpect(status().isForbidden());

        String housekeeping = tokenFor("housekeeping", DEMO_PASSWORD);
        assertThat(call(HttpMethod.GET, "/api/users", housekeeping, null).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void adminCanChangeRoleButNotTheirOwn() throws Exception {
        String username = uniqueUsername("reassign");
        long id = signup(username, "RECEPTION").get("id").asLong();
        String admin = tokenFor("admin", DEMO_PASSWORD);
        patchJson("/api/admin/users/" + id + "/approve", admin, null);

        JsonNode changed = patchJson("/api/admin/users/" + id + "/role", admin,
                Map.of("role", "HOUSEKEEPING"));
        assertThat(changed.get("roles").get(0).asText()).isEqualTo("HOUSEKEEPING");

        ResponseEntity<String> me = call(HttpMethod.GET, "/api/auth/me", admin, null);
        long adminId = body(me).get("id").asLong();
        MvcResult selfChange = patchWith("/api/admin/users/" + adminId + "/role", admin,
                Map.of("role", "PURCHASE"));
        assertThat(selfChange.getResponse().getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(selfChange.getResponse().getContentAsString()).containsIgnoringCase("your own role");
    }

    @Test
    void adminListFiltersByStatusAndRole() throws Exception {
        String username = uniqueUsername("filter");
        signup(username, "HOUSEKEEPING");
        String admin = tokenFor("admin", DEMO_PASSWORD);

        ResponseEntity<String> pending = call(HttpMethod.GET,
                "/api/users?status=PENDING&role=HOUSEKEEPING&size=100", admin, null);
        assertThat(pending.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pending.getBody()).contains(username);

        ResponseEntity<String> active = call(HttpMethod.GET,
                "/api/users?status=ACTIVE&role=HOUSEKEEPING&size=100", admin, null);
        assertThat(active.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(active.getBody()).doesNotContain(username);
    }

    // -------------------------------------------------------- password reset

    @Test
    void resetTokenIsSingleUseAndChangesThePassword() throws Exception {
        String username = uniqueUsername("reset");
        long id = signup(username, "PURCHASE").get("id").asLong();
        String admin = tokenFor("admin", DEMO_PASSWORD);
        patchJson("/api/admin/users/" + id + "/approve", admin, null);

        ResponseEntity<String> requested = call(HttpMethod.POST, "/api/auth/forgot-password", null,
                Map.of("email", username + "@example.com"));
        assertThat(requested.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = body(requested).get("resetToken").asText();
        // The dev profile exposes the token because no mail delivery is configured.
        assertThat(token).isNotBlank();

        ResponseEntity<String> verified = call(HttpMethod.GET,
                "/api/auth/reset-password/verify?token=" + token, null, null);
        assertThat(body(verified).get("valid").asBoolean()).isTrue();

        ResponseEntity<String> reset = call(HttpMethod.POST, "/api/auth/reset-password", null,
                Map.of("token", token, "newPassword", "ResetPass123", "confirmPassword", "ResetPass123"));
        assertThat(reset.getStatusCode()).isEqualTo(HttpStatus.OK);

        // The same token can never be used twice.
        ResponseEntity<String> replay = call(HttpMethod.POST, "/api/auth/reset-password", null,
                Map.of("token", token, "newPassword", "ResetPass123", "confirmPassword", "ResetPass123"));
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // MockMvc: HttpURLConnection cannot read the body of a 401 on a streaming POST.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", NEW_PASSWORD))))
                .andExpect(status().isUnauthorized());

        String fresh = tokenFor(username, "ResetPass123");
        assertThat(fresh).isNotBlank();
    }

    @Test
    void unknownEmailGetsTheSameNeutralResponse() throws Exception {
        ResponseEntity<String> response = call(HttpMethod.POST, "/api/auth/forgot-password", null,
                Map.of("email", uniqueUsername("nobody") + "@example.com"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(body(response).get("resetToken").isNull()).isTrue();
        assertThat(response.getBody()).containsIgnoringCase("if that email");
    }
}
