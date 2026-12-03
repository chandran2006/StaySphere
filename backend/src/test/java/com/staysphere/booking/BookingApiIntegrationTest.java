package com.staysphere.booking;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** Booking creation, overlap rejection, availability search and concurrent attempts. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class BookingApiIntegrationTest {

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ObjectMapper objectMapper;

    private String login() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = rest.exchange("/api/auth/login", HttpMethod.POST,
                new HttpEntity<>(Map.of("username", "admin", "password", "StaySphere@123"), headers), String.class);
        return objectMapper.readTree(response.getBody()).get("token").asText();
    }

    private HttpEntity<Object> entity(Object body, String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return new HttpEntity<>(body, headers);
    }

    private long firstAvailableRoom(String token, LocalDate in, LocalDate out) throws Exception {
        ResponseEntity<String> response = rest.exchange(
                "/api/rooms/availability?checkIn=" + in + "&checkOut=" + out,
                HttpMethod.GET, entity(null, token), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode rooms = objectMapper.readTree(response.getBody()).get("rooms");
        assertThat(rooms.size()).isGreaterThan(0);
        return rooms.get(0).get("id").asLong();
    }

    private Map<String, Object> bookingBody(long guestId, long roomId, LocalDate in, LocalDate out) {
        return Map.of(
                "guestId", guestId,
                "roomId", roomId,
                "checkInDate", in.toString(),
                "checkOutDate", out.toString(),
                "adults", 2,
                "children", 0);
    }

    @Test
    void bookingIsCreatedAndOverlappingBookingIsRejected() throws Exception {
        String token = login();
        long guestId = objectMapper.readTree(rest.exchange("/api/guests?size=1", HttpMethod.GET,
                entity(null, token), String.class).getBody()).get("content").get(0).get("id").asLong();

        LocalDate in = LocalDate.now().plusDays(150);
        LocalDate out = in.plusDays(3);
        long roomId = firstAvailableRoom(token, in, out);

        ResponseEntity<String> created = rest.exchange("/api/bookings", HttpMethod.POST,
                entity(bookingBody(guestId, roomId, in, out), token), String.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode booking = objectMapper.readTree(created.getBody());
        assertThat(booking.get("status").asText()).isEqualTo("CONFIRMED");
        assertThat(booking.get("nights").asInt()).isEqualTo(3);
        assertThat(booking.get("totalAmount").asDouble()).isGreaterThan(0);
        assertThat(booking.get("bookingRef").asText()).isNotBlank();

        // Same room, overlapping range -> POST must be refused with 409.
        ResponseEntity<String> overlap = rest.exchange("/api/bookings", HttpMethod.POST,
                entity(bookingBody(guestId, roomId, in.plusDays(1), out.plusDays(2)), token), String.class);
        assertThat(overlap.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(overlap.getBody()).containsIgnoringCase("already booked");

        // The room must no longer be offered for those dates.
        ResponseEntity<String> availability = rest.exchange(
                "/api/rooms/availability?checkIn=" + in + "&checkOut=" + out,
                HttpMethod.GET, entity(null, token), String.class);
        JsonNode rooms = objectMapper.readTree(availability.getBody()).get("rooms");
        List<Long> ids = new ArrayList<>();
        rooms.forEach(node -> ids.add(node.get("id").asLong()));
        assertThat(ids).doesNotContain(roomId);

        // Adjacent dates are NOT an overlap (checkout day can be the next arrival).
        ResponseEntity<String> adjacent = rest.exchange("/api/bookings", HttpMethod.POST,
                entity(bookingBody(guestId, roomId, out, out.plusDays(2)), token), String.class);
        assertThat(adjacent.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void invertedDatesAreRejectedByValidationOrBusinessRule() throws Exception {
        String token = login();
        long guestId = objectMapper.readTree(rest.exchange("/api/guests?size=1", HttpMethod.GET,
                entity(null, token), String.class).getBody()).get("content").get(0).get("id").asLong();
        LocalDate in = LocalDate.now().plusDays(170);
        long roomId = firstAvailableRoom(token, in, in.plusDays(2));

        ResponseEntity<String> response = rest.exchange("/api/bookings", HttpMethod.POST,
                entity(bookingBody(guestId, roomId, in.plusDays(2), in), token), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void onlyOneOfSeveralConcurrentBookingsForTheSameRoomSucceeds() throws Exception {
        String token = login();
        long guestId = objectMapper.readTree(rest.exchange("/api/guests?size=1", HttpMethod.GET,
                entity(null, token), String.class).getBody()).get("content").get(0).get("id").asLong();

        LocalDate in = LocalDate.now().plusDays(200);
        LocalDate out = in.plusDays(2);
        long roomId = firstAvailableRoom(token, in, out);

        int attempts = 4;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            tasks.add(() -> {
                start.await();
                ResponseEntity<String> response = rest.exchange("/api/bookings", HttpMethod.POST,
                        entity(bookingBody(guestId, roomId, in, out), token), String.class);
                return response.getStatusCode().value();
            });
        }

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> task : tasks) {
            futures.add(pool.submit(task));
        }
        start.countDown();

        int created = 0;
        int conflicted = 0;
        for (Future<Integer> future : futures) {
            int status = future.get();
            if (status == 201) {
                created++;
            } else if (status == 409) {
                conflicted++;
            }
        }
        pool.shutdown();

        assertThat(created).isEqualTo(1);
        assertThat(conflicted).isEqualTo(attempts - 1);
    }
}
