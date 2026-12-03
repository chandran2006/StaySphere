package com.staysphere.service;

import com.staysphere.dto.BillingDtos;
import com.staysphere.dto.BookingDtos;
import com.staysphere.dto.GuestDtos;
import com.staysphere.entity.Guest;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.BillingMapper;
import com.staysphere.mapper.BookingMapper;
import com.staysphere.mapper.GuestMapper;
import com.staysphere.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Profile("!demo")
@RequiredArgsConstructor
public class GuestService {

    private final GuestRepository guestRepository;
    private final BookingRepository bookingRepository;
    private final BillRepository billRepository;
    private final CheckInRepository checkInRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Page<GuestDtos.GuestResponse> search(String query, Boolean active, Pageable pageable) {
        Specification<Guest> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), term),
                        cb.like(cb.lower(root.get("lastName")), term),
                        cb.like(cb.lower(root.get("email")), term),
                        cb.like(root.get("phone"), term),
                        cb.like(cb.lower(root.get("idProofNumber")), term)));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("active"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return guestRepository.findAll(spec, pageable).map(GuestMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public GuestDtos.GuestResponse get(Long id) {
        return GuestMapper.toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public GuestDtos.GuestDetailResponse detail(Long id) {
        Guest guest = require(id);
        long stays = bookingRepository.countCompletedStaysByGuest(id);
        long activeBookings = bookingRepository.findAll(
                        (root, cq, cb) -> cb.and(
                                cb.equal(root.get("guest").get("id"), id),
                                root.get("status").in(
                                        com.staysphere.enums.BookingStatus.PENDING,
                                        com.staysphere.enums.BookingStatus.CONFIRMED,
                                        com.staysphere.enums.BookingStatus.CHECKED_IN)))
                .size();
        return new GuestDtos.GuestDetailResponse(
                GuestMapper.toResponse(guest),
                stays,
                activeBookings,
                guestRepository.totalSpendingByGuest(id));
    }

    @Transactional
    public GuestDtos.GuestResponse create(GuestDtos.GuestRequest request) {
        String email = request.email().trim().toLowerCase();
        if (guestRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A guest with this email already exists");
        }
        if (request.idProofNumber() != null && !request.idProofNumber().isBlank()
                && guestRepository.existsByIdProofNumber(request.idProofNumber().trim())) {
            throw new ConflictException("A guest with this ID proof number already exists");
        }
        Guest guest = Guest.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(email)
                .phone(request.phone().trim())
                .address(request.address())
                .idProofType(request.idProofType())
                .idProofNumber(request.idProofNumber() == null ? null : request.idProofNumber().trim())
                .active(true)
                .build();
        guestRepository.save(guest);
        auditService.log("GUEST_CREATED", "GUEST", guest.getId(), "Registered guest " + guest.getFullName());
        return GuestMapper.toResponse(guest);
    }

    @Transactional
    public GuestDtos.GuestResponse update(Long id, GuestDtos.GuestRequest request) {
        Guest guest = require(id);
        String email = request.email().trim().toLowerCase();
        guestRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ConflictException("Another guest already uses this email");
            }
        });
        if (request.idProofNumber() != null && !request.idProofNumber().isBlank()) {
            String proof = request.idProofNumber().trim();
            if (!proof.equals(guest.getIdProofNumber()) && guestRepository.existsByIdProofNumber(proof)) {
                throw new ConflictException("Another guest already uses this ID proof number");
            }
            guest.setIdProofNumber(proof);
        }
        guest.setFirstName(request.firstName().trim());
        guest.setLastName(request.lastName().trim());
        guest.setEmail(email);
        guest.setPhone(request.phone().trim());
        guest.setAddress(request.address());
        guest.setIdProofType(request.idProofType());
        guestRepository.save(guest);
        auditService.log("GUEST_UPDATED", "GUEST", guest.getId(), "Updated guest " + guest.getFullName());
        return GuestMapper.toResponse(guest);
    }

    /** Soft delete: booking history must remain referentially intact. */
    @Transactional
    public void deactivate(Long id) {
        Guest guest = require(id);
        if (!guest.isActive()) {
            return;
        }
        boolean hasActiveStay = bookingRepository.findAll((root, cq, cb) -> cb.and(
                cb.equal(root.get("guest").get("id"), id),
                root.get("status").in(com.staysphere.enums.BookingStatus.CONFIRMED,
                        com.staysphere.enums.BookingStatus.CHECKED_IN))).size() > 0;
        if (hasActiveStay) {
            throw new ConflictException("Cannot deactivate a guest with active or upcoming bookings");
        }
        guest.setActive(false);
        guestRepository.save(guest);
        auditService.log("GUEST_DEACTIVATED", "GUEST", guest.getId(), "Deactivated guest " + guest.getFullName());
    }

    @Transactional(readOnly = true)
    public List<BookingDtos.BookingResponse> bookings(Long guestId) {
        require(guestId);
        return bookingRepository.findAll((root, cq, cb) ->
                        cb.equal(root.get("guest").get("id"), guestId),
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "checkInDate"))
                .stream()
                .map(b -> BookingMapper.toResponse(b,
                        checkInRepository.existsByBookingId(b.getId()),
                        billRepository.existsByBookingId(b.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BillingDtos.BillResponse> bills(Long guestId) {
        require(guestId);
        return billRepository.findAll((root, cq, cb) ->
                        cb.equal(root.get("guest").get("id"), guestId),
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "generatedAt"))
                .stream().map(BillingMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public Guest require(Long id) {
        return guestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found: " + id));
    }
}
