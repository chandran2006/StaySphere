package com.staysphere.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Stock guards and the purchase-order approval/receipt workflow. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class InventoryPurchaseIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ObjectMapper objectMapper;

    private String login(String username) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = rest.exchange("/api/auth/login", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", username, "password", "StaySphere@123"), headers), String.class);
        return objectMapper.readTree(response.getBody()).get("token").asText();
    }

    private HttpEntity<Object> entity(Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return new HttpEntity<>(body, headers);
    }

    private JsonNode amenities(String token) throws Exception {
        return objectMapper.readTree(rest.exchange("/api/amenities?size=200", HttpMethod.GET,
                entity(null, token), String.class).getBody()).get("content");
    }

    private double stockOf(JsonNode amenities, long amenityId) {
        for (JsonNode amenity : amenities) {
            if (amenity.get("id").asLong() == amenityId) {
                return amenity.get("stockQuantity").asDouble();
            }
        }
        throw new AssertionError("Amenity not found: " + amenityId);
    }

    @Test
    void stockOutBeyondAvailableQuantityIsRejectedAndStockStaysNonNegative() throws Exception {
        String token = login("purchase");
        JsonNode amenities = amenities(token);
        assertThat(amenities.size()).isGreaterThan(0);
        long amenityId = amenities.get(0).get("id").asLong();
        double opening = stockOf(amenities, amenityId);

        ResponseEntity<String> tooMuch = rest.exchange("/api/inventory/stock-out", HttpMethod.POST,
                entity(Map.of("amenityId", amenityId, "quantity", opening + 1000), token), String.class);
        assertThat(tooMuch.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<String> stockIn = rest.exchange("/api/inventory/stock-in", HttpMethod.POST,
                entity(Map.of("amenityId", amenityId, "quantity", 5, "unitCost", 10), token), String.class);
        assertThat(stockIn.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(stockOf(amenities(token), amenityId)).isEqualTo(opening + 5);

        ResponseEntity<String> stockOut = rest.exchange("/api/inventory/stock-out", HttpMethod.POST,
                entity(Map.of("amenityId", amenityId, "quantity", 5), token), String.class);
        assertThat(stockOut.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(stockOf(amenities(token), amenityId)).isEqualTo(opening);

        JsonNode ledger = objectMapper.readTree(rest.exchange(
                "/api/inventory/transactions?amenityId=" + amenityId + "&size=5",
                HttpMethod.GET, entity(null, token), String.class).getBody()).get("content");
        assertThat(ledger.size()).isGreaterThan(0);
        double balanceAfter = ledger.get(0).get("balanceAfter").asDouble();
        assertThat(balanceAfter).isGreaterThanOrEqualTo(0);
    }

    @Test
    void purchaseOrderCannotBeReceivedBeforeApprovalAndIsOnlyReceivedOnce() throws Exception {
        String purchase = login("purchase");
        String admin = login("admin");

        JsonNode amenities = amenities(purchase);
        long amenityId = amenities.get(0).get("id").asLong();
        double openingStock = stockOf(amenities, amenityId);
        String unitPrice = amenities.get(0).get("unitCost").asText();

        JsonNode vendors = objectMapper.readTree(rest.exchange("/api/vendors/active", HttpMethod.GET,
                entity(null, purchase), String.class).getBody());
        assertThat(vendors.size()).isGreaterThan(0);
        long vendorId = vendors.get(0).get("id").asLong();

        Map<String, Object> orderRequest = Map.of(
                "vendorId", vendorId,
                "expectedDeliveryDate", LocalDate.now().plusDays(4).toString(),
                "notes", "Integration test order",
                "submit", true,
                "lines", List.of(Map.of("amenityId", amenityId, "quantity", 10,
                        "unitPrice", Double.parseDouble(unitPrice))));

        ResponseEntity<String> created = rest.exchange("/api/purchase-orders", HttpMethod.POST,
                entity(orderRequest, purchase), String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode order = objectMapper.readTree(created.getBody());
        long poId = order.get("id").asLong();
        assertThat(order.get("status").asText()).isEqualTo("PENDING_APPROVAL");
        JsonNode line = order.get("lines").get(0);
        long lineId = line.get("id").asLong();
        assertThat(line.get("lineTotal").asDouble()).isEqualTo(10.0 * Double.parseDouble(unitPrice));
        assertThat(line.get("pendingQuantity").asDouble()).isEqualTo(10.0);

        ResponseEntity<String> receiveEarly = rest.exchange("/api/purchase-orders/" + poId + "/receive",
                HttpMethod.POST, entity(Map.of("lines", List.of(Map.of("lineId", lineId, "receivedQuantity", 10))), purchase), String.class);
        assertThat(receiveEarly.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        ResponseEntity<String> purchaseApprove = rest.exchange("/api/purchase-orders/" + poId + "/approve",
                HttpMethod.POST, entity(null, purchase), String.class);
        assertThat(purchaseApprove.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        ResponseEntity<String> approved = rest.exchange("/api/purchase-orders/" + poId + "/approve",
                HttpMethod.POST, entity(null, admin), String.class);
        assertThat(approved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(approved.getBody()).get("status").asText()).isEqualTo("APPROVED");

        ResponseEntity<String> received = rest.exchange("/api/purchase-orders/" + poId + "/receive",
                HttpMethod.POST, entity(Map.of("lines", List.of(Map.of("lineId", lineId, "receivedQuantity", 10))), purchase), String.class);
        assertThat(received.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(objectMapper.readTree(received.getBody()).get("status").asText()).isEqualTo("RECEIVED");
        assertThat(stockOf(amenities(purchase), amenityId)).isEqualTo(openingStock + 10);

        ResponseEntity<String> receiveAgain = rest.exchange("/api/purchase-orders/" + poId + "/receive",
                HttpMethod.POST, entity(Map.of("lines", List.of(Map.of("lineId", lineId, "receivedQuantity", 10))), purchase), String.class);
        assertThat(receiveAgain.getStatusCode().is2xxSuccessful()).isFalse();
        assertThat(stockOf(amenities(purchase), amenityId))
                .as("receiving twice must not add stock again")
                .isEqualTo(openingStock + 10);
    }
}
