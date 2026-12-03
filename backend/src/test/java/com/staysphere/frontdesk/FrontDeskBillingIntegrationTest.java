package com.staysphere.frontdesk;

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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Check-in, billing, payment, invoice and check-out including housekeeping handover. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class FrontDeskBillingIntegrationTest {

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

    @Test
    void fullStayLifecycleFromBookingToCheckoutWithInvoiceAndCleaningTask() throws Exception {
        String token = login("reception");
        LocalDate in = LocalDate.now();
        LocalDate out = in.plusDays(2);

        long guestId = objectMapper.readTree(rest.exchange("/api/guests?size=1", HttpMethod.GET,
                entity(null, token), String.class).getBody()).get("content").get(0).get("id").asLong();

        JsonNode available = objectMapper.readTree(rest.exchange(
                "/api/rooms/availability?checkIn=" + in + "&checkOut=" + out,
                HttpMethod.GET, entity(null, token), String.class).getBody()).get("rooms");
        assertThat(available.size()).isGreaterThan(0);
        long roomId = available.get(0).get("id").asLong();

        ResponseEntity<String> created = rest.exchange("/api/bookings", HttpMethod.POST,
                entity(Map.of("guestId", guestId, "roomId", roomId,
                        "checkInDate", in.toString(), "checkOutDate", out.toString(),
                        "adults", 2, "children", 0), token), String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long bookingId = objectMapper.readTree(created.getBody()).get("id").asLong();

        ResponseEntity<String> checkedIn = rest.exchange("/api/check-ins", HttpMethod.POST,
                entity(Map.of("bookingId", bookingId, "idVerified", true), token), String.class);
        assertThat(checkedIn.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(objectMapper.readTree(checkedIn.getBody()).get("roomNumber").asText()).isNotBlank();

        ResponseEntity<String> duplicateCheckIn = rest.exchange("/api/check-ins", HttpMethod.POST,
                entity(Map.of("bookingId", bookingId, "idVerified", true), token), String.class);
        assertThat(duplicateCheckIn.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        ResponseEntity<String> billResponse = rest.exchange("/api/bills", HttpMethod.POST,
                entity(Map.of("bookingId", bookingId, "foodCharges", 500, "additionalServices", 250, "discount", 100), token), String.class);
        assertThat(billResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode bill = objectMapper.readTree(billResponse.getBody());
        long billId = bill.get("id").asLong();
        assertThat(bill.get("grandTotal").asDouble()).isGreaterThan(0);
        assertThat(bill.get("paymentStatus").asText()).isEqualTo("PENDING");
        assertThat(bill.get("lines").size()).isGreaterThanOrEqualTo(1);

        ResponseEntity<String> duplicateBill = rest.exchange("/api/bills", HttpMethod.POST,
                entity(Map.of("bookingId", bookingId), token), String.class);
        assertThat(duplicateBill.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        ResponseEntity<String> invoice = rest.exchange("/api/bills/" + billId + "/invoice", HttpMethod.GET,
                entity(null, token), String.class);
        assertThat(invoice.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode invoiceBody = objectMapper.readTree(invoice.getBody());
        assertThat(invoiceBody.get("invoiceNumber").asText()).isNotBlank();
        assertThat(invoiceBody.get("hotelGstin").asText()).isNotBlank();
        assertThat(invoiceBody.get("bill").get("guestName").asText()).isNotBlank();

        ResponseEntity<String> payment = rest.exchange("/api/bills/" + billId + "/payments", HttpMethod.POST,
                entity(Map.of("amount", 1000, "method", "CASH"), token), String.class);
        assertThat(payment.getStatusCode().is2xxSuccessful()).isTrue();

        ResponseEntity<String> paidBill = rest.exchange("/api/bills/" + billId, HttpMethod.GET,
                entity(null, token), String.class);
        JsonNode refreshed = objectMapper.readTree(paidBill.getBody());
        assertThat(refreshed.get("amountPaid").asDouble()).isEqualTo(1000.0);
        assertThat(refreshed.get("paymentStatus").asText()).isEqualTo("PARTIALLY_PAID");

        ResponseEntity<String> checkOut = rest.exchange("/api/check-outs", HttpMethod.POST,
                entity(Map.of("bookingId", bookingId, "method", "CASH", "amount", 0), token), String.class);
        assertThat(checkOut.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode checkoutBody = objectMapper.readTree(checkOut.getBody());
        assertThat(checkoutBody.get("housekeepingTask").asText()).contains("Cleaning task");
        assertThat(checkoutBody.get("checkIn").get("status").asText()).isEqualTo("CHECKED_OUT");

        JsonNode booking = objectMapper.readTree(rest.exchange("/api/bookings/" + bookingId, HttpMethod.GET,
                entity(null, token), String.class).getBody());
        assertThat(booking.get("status").asText()).isEqualTo("CHECKED_OUT");

        JsonNode room = objectMapper.readTree(rest.exchange("/api/rooms/" + roomId, HttpMethod.GET,
                entity(null, token), String.class).getBody());
        assertThat(room.get("status").asText()).isEqualTo("CLEANING");

        // Housekeeping endpoints are restricted to ADMIN/HOUSEKEEPING, so query as admin.
        String admin = login("admin");
        ResponseEntity<String> taskResponse = rest.exchange("/api/housekeeping/tasks?size=100", HttpMethod.GET,
                entity(null, admin), String.class);
        assertThat(taskResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode tasks = objectMapper.readTree(taskResponse.getBody()).get("content");
        boolean taskExists = false;
        for (JsonNode task : tasks) {
            if (task.get("roomId").asLong() == roomId && "PENDING".equals(task.get("status").asText())) {
                taskExists = true;
                break;
            }
        }
        assertThat(taskExists).as("a pending cleaning task is queued for the vacated room").isTrue();
    }
}
