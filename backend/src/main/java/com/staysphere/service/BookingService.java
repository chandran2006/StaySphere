package com.staysphere.service;

import com.staysphere.dto.BookingDtos;
import com.staysphere.entity.Booking;
import com.staysphere.entity.Guest;
import com.staysphere.entity.Room;
import com.staysphere.enums.BookingStatus;
import com.staysphere.enums.RoomStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.exception.RoomNotAvailableException;
import com.staysphere.mapper.BookingMapper;
import com.staysphere.repository.*;
import com.staysphere.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Booking owner.
 *
 * <p>Java mode (default): the room row is locked with {@code SELECT ... FOR UPDATE},
 * the overlap query runs under that lock and the booking is inserted in the same
 * transaction, so concurrent attempts can never both succeed. PL/SQL mode delegates
 * the identical rules to the BOOK_ROOM procedure. The REST layer never depends on a
 * frontend availability check.</p>
 */
@Service
@Profile("!demo")
@RequiredArgsConstructor
public class BookingService {

    private static final int MAX_NIGHTS = 60;

    private final BookingRepository bookingRepository;
    private final GuestRepository guestRepository;
    private final RoomRepository roomRepository;
    private final CheckInRepository checkInRepository;
    private final BillRepository billRepository;
    private final TariffService tariffService;
    private final AuditService auditService;
    private final CurrentUser currentUser;
    private final ObjectProvider<BookingPlsqlGateway> plsqlGateway;
    private final org.springframework.core.env.Environment environment;

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public Page<BookingDtos.BookingResponse> search(BookingStatus status, Long guestId, Long roomId,
                                                    LocalDate from, LocalDate to, String query,
                                                    Pageable pageable) {
        Specification<Booking> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (guestId != null) {
                predicates.add(cb.equal(root.get("guest").get("id"), guestId));
            }
            if (roomId != null) {
                predicates.add(cb.equal(root.get("room").get("id"), roomId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("checkOutDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("checkInDate"), to));
            }
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("bookingRef")), term),
                        cb.like(cb.lower(root.get("guest").get("firstName")), term),
                        cb.like(cb.lower(root.get("guest").get("lastName")), term),
                        cb.like(cb.lower(root.get("guest").get("phone")), term),
                        cb.like(cb.lower(root.get("room").get("roomNumber")), term)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return bookingRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public BookingDtos.BookingResponse get(Long id) {
        return toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.BookingResponse> calendar(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new BusinessException("Both from and to dates are required");
        }
        return bookingRepository.findForPeriod(from, to).stream()
                .filter(b -> b.getStatus() != BookingStatus.CANCELLED)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookingDtos.TariffQuote quote(Long roomId, LocalDate checkIn, LocalDate checkOut) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        validateDates(checkIn, checkOut);
        return tariffService.quote(room, checkIn, checkOut);
    }

    // ---------------------------------------------------------------- create

    @Transactional
    public BookingDtos.BookingResponse create(BookingDtos.BookingRequest request) {
        validateDates(request.checkInDate(), request.checkOutDate());
        Guest guest = guestRepository.findById(request.guestId())
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));
        if (!guest.isActive()) {
            throw new BusinessException("Guest record is deactivated");
        }

        if (environment.getProperty("staysphere.booking.plsql-enabled", Boolean.class, false)
                && plsqlGateway.getIfAvailable() != null) {
            Long id = plsqlGateway.getObject().bookRoom(
                    guest.getId(), request.roomId(), request.checkInDate(), request.checkOutDate(),
                    request.adults(), request.children() == null ? 0 : request.children(),
                    request.specialRequests());
            auditService.log("BOOKING_CREATED", "BOOKING", id, "Created via PL/SQL BOOK_ROOM");
            return toResponse(require(id));
        }

        // --- Java mode: lock the room row, then re-check overlap inside the same transaction.
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        int children = request.children() == null ? 0 : request.children();
        ensureBookable(room, request.adults(), children);

        List<Booking> conflicts = bookingRepository.findOverlapping(
                room.getId(), request.checkInDate(), request.checkOutDate(), null);
        if (!conflicts.isEmpty()) {
            throw new RoomNotAvailableException("Room " + room.getRoomNumber()
                    + " is already booked for the selected dates");
        }

        BookingDtos.TariffQuote quote = tariffService.quote(room, request.checkInDate(), request.checkOutDate());

        Booking booking = Booking.builder()
                .bookingRef(nextBookingRef())
                .guest(guest)
                .room(room)
                .bookedBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .bookingDate(LocalDate.now())
                .checkInDate(request.checkInDate())
                .checkOutDate(request.checkOutDate())
                .adults(request.adults())
                .children(children)
                .status(BookingStatus.CONFIRMED)
                .nightlyTariff(quote.nightlyTariff())
                .nights(quote.nights())
                .totalAmount(quote.totalAmount())
                .seasonCode(quote.seasonCode())
                .specialRequests(request.specialRequests())
                .build();
        bookingRepository.save(booking);

        // A room that is due for arrival today is shown as RESERVED until check-in.
        if (!request.checkInDate().isAfter(LocalDate.now())
                && room.getStatus() == RoomStatus.AVAILABLE) {
            room.setStatus(RoomStatus.RESERVED);
            roomRepository.save(room);
        }

        auditService.log("BOOKING_CREATED", "BOOKING", booking.getId(),
                "Booking " + booking.getBookingRef() + " for " + guest.getFullName()
                        + ", room " + room.getRoomNumber());
        return toResponse(booking);
    }

    // ---------------------------------------------------------------- modify

    @Transactional
    public BookingDtos.BookingResponse modify(Long id, BookingDtos.BookingModifyRequest request) {
        Booking booking = require(id);
        if (booking.getStatus() == BookingStatus.CHECKED_IN) {
            throw new BusinessException("A checked-in stay cannot be re-dated; extend at the front desk");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException("Only confirmed or pending bookings can be modified");
        }
        validateDates(request.checkInDate(), request.checkOutDate());

        Room room = roomRepository.findByIdForUpdate(
                        request.roomId() == null ? booking.getRoom().getId() : request.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        int children = request.children() == null ? 0 : request.children();
        ensureBookable(room, request.adults(), children);

        List<Booking> conflicts = bookingRepository.findOverlapping(
                room.getId(), request.checkInDate(), request.checkOutDate(), booking.getId());
        if (!conflicts.isEmpty()) {
            throw new RoomNotAvailableException("Room " + room.getRoomNumber()
                    + " is already booked for the selected dates");
        }

        BookingDtos.TariffQuote quote = tariffService.quote(room, request.checkInDate(), request.checkOutDate());
        booking.setRoom(room);
        booking.setCheckInDate(request.checkInDate());
        booking.setCheckOutDate(request.checkOutDate());
        booking.setAdults(request.adults());
        booking.setChildren(children);
        booking.setSpecialRequests(request.specialRequests());
        booking.setNightlyTariff(quote.nightlyTariff());
        booking.setNights(quote.nights());
        booking.setTotalAmount(quote.totalAmount());
        booking.setSeasonCode(quote.seasonCode());
        bookingRepository.save(booking);

        auditService.log("BOOKING_MODIFIED", "BOOKING", booking.getId(),
                "Booking " + booking.getBookingRef() + " re-dated to "
                        + request.checkInDate() + " - " + request.checkOutDate());
        return toResponse(booking);
    }

    // ---------------------------------------------------------------- cancel

    @Transactional
    public BookingDtos.BookingResponse cancel(Long id, String reason) {
        Booking booking = require(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking is already cancelled");
        }
        if (booking.getStatus() == BookingStatus.CHECKED_IN) {
            throw new BusinessException("A checked-in guest must be checked out, not cancelled");
        }
        if (booking.getStatus() == BookingStatus.CHECKED_OUT) {
            throw new BusinessException("A completed stay cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(java.time.LocalDateTime.now());
        booking.setCancellationReason(reason);
        bookingRepository.save(booking);

        Room room = booking.getRoom();
        if (room.getStatus() == RoomStatus.RESERVED
                && bookingRepository.findOverlapping(room.getId(), LocalDate.now(),
                        LocalDate.now().plusDays(1), id).isEmpty()) {
            room.setStatus(RoomStatus.AVAILABLE);
            roomRepository.save(room);
        }
        auditService.log("BOOKING_CANCELLED", "BOOKING", booking.getId(),
                "Booking " + booking.getBookingRef() + " cancelled. Reason: " + reason);
        return toResponse(booking);
    }

    // --------------------------------------------------------------- helpers

    private void validateDates(LocalDate checkIn, LocalDate checkOut) {
        if (checkIn == null || checkOut == null) {
            throw new BusinessException("Check-in and check-out dates are required");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BusinessException("Check-out must be at least one night after check-in");
        }
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BusinessException("Check-in date cannot be in the past");
        }
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights > MAX_NIGHTS) {
            throw new BusinessException("Stays longer than " + MAX_NIGHTS + " nights must be arranged with the manager");
        }
    }

    private void ensureBookable(Room room, int adults, int children) {
        if (room.getStatus() == RoomStatus.OUT_OF_SERVICE || room.getStatus() == RoomStatus.MAINTENANCE) {
            throw new BusinessException("Room " + room.getRoomNumber() + " is not available for sale");
        }
        if (adults + children > room.getMaxCapacity()) {
            throw new BusinessException("Room " + room.getRoomNumber() + " holds at most "
                    + room.getMaxCapacity() + " guests");
        }
    }

    private String nextBookingRef() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String ref = "SS-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                    + UUID.randomUUID().toString().substring(0, 4).toUpperCase(Locale.ROOT);
            if (!bookingRepository.existsByBookingRef(ref)) {
                return ref;
            }
        }
        throw new ConflictException("Could not allocate a booking reference, please retry");
    }

    private BookingDtos.BookingResponse toResponse(Booking b) {
        return BookingMapper.toResponse(b,
                checkInRepository.existsByBookingId(b.getId()),
                billRepository.existsByBookingId(b.getId()));
    }

    @Transactional(readOnly = true)
    public Booking require(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    @Transactional(readOnly = true)
    public BigDecimal bookingValue(Booking booking) {
        return booking.getTotalAmount();
    }
}
