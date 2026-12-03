package com.staysphere.demo;

import com.staysphere.dto.BookingDtos;
import com.staysphere.enums.BookingStatus;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.BookingService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoBookingService extends BookingService {

    public DemoBookingService() {
        super(null, null, null, null, null, null, null, null, null, null);
    }

    @Override
    public Page<BookingDtos.BookingResponse> search(BookingStatus status, Long guestId, Long roomId,
                                                    LocalDate from, LocalDate to, String query,
                                                    Pageable pageable) {
        LocalDate today = LocalDate.now();
        List<BookingDtos.BookingResponse> filtered = DemoDataStore.bookings(today).stream()
                .filter(b -> status == null || b.status() == status)
                .filter(b -> guestId == null || b.guestId().equals(guestId))
                .filter(b -> roomId == null || b.roomId().equals(roomId))
                .filter(b -> query == null || query.isBlank()
                        || b.guestName().toLowerCase().contains(query.toLowerCase())
                        || b.bookingRef().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<BookingDtos.BookingResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public BookingDtos.BookingResponse get(Long id) {
        LocalDate today = LocalDate.now();
        return DemoDataStore.bookings(today).stream().filter(b -> b.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    @Override
    public List<BookingDtos.BookingResponse> calendar(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now();
        return DemoDataStore.bookings(today).stream()
                .filter(b -> b.status() != BookingStatus.CANCELLED)
                .filter(b -> !b.checkOutDate().isBefore(from) && !b.checkInDate().isAfter(to))
                .toList();
    }

    @Override
    public BookingDtos.TariffQuote quote(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        int nights = (int) java.time.temporal.ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal nightly = new BigDecimal("4200.00");
        return new BookingDtos.TariffQuote(roomId, "Deluxe", nightly, "NORMAL", "Normal Season",
                BigDecimal.ONE, nightly, nights, nightly.multiply(BigDecimal.valueOf(nights)));
    }

    @Override
    public BookingDtos.BookingResponse create(BookingDtos.BookingRequest request) {
        throw new com.staysphere.exception.BusinessException("Booking creation is not available in demo mode");
    }

    @Override
    public BookingDtos.BookingResponse modify(Long id, BookingDtos.BookingModifyRequest request) {
        throw new com.staysphere.exception.BusinessException("Booking modification is not available in demo mode");
    }

    @Override
    public BookingDtos.BookingResponse cancel(Long id, String reason) {
        throw new com.staysphere.exception.BusinessException("Booking cancellation is not available in demo mode");
    }
}
