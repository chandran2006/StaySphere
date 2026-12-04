package com.staysphere.service;

import com.staysphere.dto.BillingDtos;
import com.staysphere.entity.*;
import com.staysphere.enums.*;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.BillingMapper;
import com.staysphere.repository.*;
import com.staysphere.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class CheckInOutService {

    private final BookingRepository bookingRepository;
    private final CheckInRepository checkInRepository;
    private final RoomRepository roomRepository;
    private final BillingService billingService;
    private final HousekeepingService housekeepingService;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    // ---------------------------------------------------------------- check-in

    @Transactional
    public BillingDtos.CheckInResponse checkIn(BillingDtos.CheckInRequest request) {
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (checkInRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("This booking is already checked in");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessException("Only confirmed bookings can be checked in (current status: "
                    + booking.getStatus() + ")");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(booking.getCheckInDate())) {
            throw new BusinessException("Arrival date is " + booking.getCheckInDate()
                    + ". Early check-in needs a manager override.");
        }
        if (!today.isBefore(booking.getCheckOutDate())) {
            throw new BusinessException("The booking's stay window has already ended");
        }
        if (!request.idVerified()) {
            throw new BusinessException("Guest identity must be verified before check-in");
        }

        CheckIn checkIn = roomRepository.withLock("room:" + booking.getRoom().getId(), () -> {
            Room room = roomRepository.findById(booking.getRoom().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
            if (room.getStatus() == RoomStatus.OUT_OF_SERVICE || room.getStatus() == RoomStatus.MAINTENANCE) {
                throw new ConflictException("Room " + room.getRoomNumber() + " is under maintenance");
            }
            if (room.getStatus() == RoomStatus.OCCUPIED) {
                throw new ConflictException("Room " + room.getRoomNumber() + " is already occupied");
            }

            CheckIn record = CheckIn.builder()
                    .booking(booking)
                    .actualCheckIn(LocalDateTime.now())
                    .status(CheckInStatus.CHECKED_IN)
                    .handledBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                    .idVerified(true)
                    .notes(request.notes())
                    .build();
            checkInRepository.save(record);

            booking.setStatus(BookingStatus.CHECKED_IN);
            bookingRepository.save(booking);

            room.setStatus(RoomStatus.OCCUPIED);
            roomRepository.save(room);
            return record;
        });

        auditService.log("GUEST_CHECKED_IN", "BOOKING", booking.getId(),
                "Guest " + booking.getGuest().getFullName() + " checked into room "
                        + booking.getRoom().getRoomNumber());
        return BillingMapper.toResponse(checkIn);
    }

    // --------------------------------------------------------------- check-out

    @Transactional
    public BillingDtos.CheckOutResponse checkOut(BillingDtos.CheckOutRequest request) {
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        CheckIn checkIn = checkInRepository.findByBookingId(booking.getId())
                .orElseThrow(() -> new BusinessException("No check-in record exists for this booking"));
        if (checkIn.getStatus() == CheckInStatus.CHECKED_OUT) {
            throw new ConflictException("Guest is already checked out");
        }
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new BusinessException("Only checked-in guests can check out");
        }

        Bill bill = billingService.getOrCreateBill(booking,
                request.foodCharges(), request.additionalServices(),
                request.discount(), request.notes());

        BillingDtos.PaymentResponse payment = null;
        BigDecimal amount = request.amount() == null ? bill.getBalanceDue() : request.amount();
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            payment = billingService.addPayment(bill.getId(), new BillingDtos.PaymentRequest(
                    amount, request.method(), request.referenceNo(), request.notes()));
        }

        checkIn.setActualCheckOut(LocalDateTime.now());
        checkIn.setStatus(CheckInStatus.CHECKED_OUT);
        checkInRepository.save(checkIn);

        booking.setStatus(BookingStatus.CHECKED_OUT);
        bookingRepository.save(booking);

        Room room = roomRepository.withLock("room:" + booking.getRoom().getId(), () -> {
            Room current = roomRepository.findById(booking.getRoom().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
            current.setStatus(RoomStatus.CLEANING);
            return roomRepository.save(current);
        });

        HousekeepingTask task = housekeepingService.createAutoCleaningTask(room);

        auditService.log("GUEST_CHECKED_OUT", "BOOKING", booking.getId(),
                "Guest " + booking.getGuest().getFullName() + " checked out of room "
                        + room.getRoomNumber());

        Bill refreshed = billingService.require(bill.getId());
        return new BillingDtos.CheckOutResponse(
                BillingMapper.toResponse(checkIn),
                BillingMapper.toResponse(refreshed),
                payment,
                "Cleaning task #" + task.getId() + " created for room " + room.getRoomNumber());
    }

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public Page<BillingDtos.CheckInResponse> listCheckIns(CheckInStatus status, Pageable pageable) {
        Page<CheckIn> page = status == null
                ? checkInRepository.findAll(pageable)
                : checkInRepository.findByStatus(status, pageable);
        return page.map(BillingMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public List<BillingDtos.CheckInResponse> listCheckOuts() {
        return checkInRepository.findByStatusOrdered(CheckInStatus.CHECKED_OUT).stream()
                .map(BillingMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CheckIn> todaysCheckIns() {
        return checkInRepository.findByStatusOrdered(CheckInStatus.CHECKED_IN);
    }
}
