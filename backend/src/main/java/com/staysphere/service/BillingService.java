package com.staysphere.service;

import com.staysphere.dto.BillingDtos;
import com.staysphere.entity.*;
import com.staysphere.enums.BookingStatus;
import com.staysphere.enums.PaymentStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ConflictException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.mapper.BillingMapper;
import com.staysphere.repository.*;
import com.staysphere.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Billing owner. Every monetary value is calculated server-side; the client can only
 * propose service charges, never the totals. A booking can have at most one bill
 * (unique constraint on BILLS.BOOKING_ID), so repeated check-out calls cannot duplicate
 * an invoice.
 */
@Service
@Profile("!demo")
@RequiredArgsConstructor
public class BillingService {

    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final CheckInRepository checkInRepository;
    private final AuditService auditService;
    private final CurrentUser currentUser;

    @Value("${staysphere.tax-rate:0.12}")
    private BigDecimal taxRate;

    @Value("${staysphere.hotel.name:StaySphere Residency}")
    private String hotelName;

    @Value("${staysphere.hotel.address:Charing Cross, Ooty, Tamil Nadu 643001}")
    private String hotelAddress;

    @Value("${staysphere.hotel.gstin:33STAYS1234F1Z5}")
    private String hotelGstin;

    // ------------------------------------------------------------------ reads

    @Transactional(readOnly = true)
    public Page<BillingDtos.BillResponse> search(PaymentStatus status, String query, Pageable pageable) {
        Specification<Bill> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("paymentStatus"), status));
            }
            if (query != null && !query.isBlank()) {
                String term = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("billNumber")), term),
                        cb.like(cb.lower(root.get("guest").get("firstName")), term),
                        cb.like(cb.lower(root.get("guest").get("lastName")), term),
                        cb.like(cb.lower(root.get("booking").get("bookingRef")), term)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return billRepository.findAll(spec, pageable).map(BillingMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BillingDtos.BillResponse get(Long id) {
        return BillingMapper.toResponse(require(id));
    }

    @Transactional(readOnly = true)
    public List<BillingDtos.PaymentResponse> payments(Long billId) {
        require(billId);
        return paymentRepository.findByBillIdOrderByPaidAtDesc(billId).stream()
                .map(BillingMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BillingDtos.InvoiceResponse invoice(Long billId) {
        Bill bill = require(billId);
        List<BillingDtos.PaymentResponse> payments = paymentRepository
                .findByBillIdOrderByPaidAtDesc(billId).stream()
                .map(BillingMapper::toResponse).toList();
        return new BillingDtos.InvoiceResponse(
                bill.getBillNumber(), hotelName, hotelAddress, hotelGstin,
                BillingMapper.toResponse(bill), payments, LocalDateTime.now());
    }

    // ---------------------------------------------------------------- create

    @Transactional
    public BillingDtos.BillResponse create(BillingDtos.CreateBillRequest request) {
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (billRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("An invoice already exists for this booking");
        }
        Bill bill = generateBill(booking,
                request.foodCharges(), request.additionalServices(), request.discount(), request.notes());
        auditService.log("BILL_GENERATED", "BILL", bill.getId(),
                "Invoice " + bill.getBillNumber() + " for booking " + booking.getBookingRef());
        return BillingMapper.toResponse(bill);
    }

    /**
     * Idempotent get-or-create used by check-out: an existing invoice is returned untouched
     * so historical amounts are preserved.
     */
    @Transactional
    public Bill getOrCreateBill(Booking booking, BigDecimal food, BigDecimal additional,
                                BigDecimal discount, String notes) {
        return billRepository.findByBookingId(booking.getId())
                .orElseGet(() -> generateBill(booking, food, additional, discount, notes));
    }

    private Bill generateBill(Booking booking, BigDecimal food, BigDecimal additional,
                              BigDecimal discount, String notes) {
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.PENDING) {
            throw new BusinessException("Only checked-in or checked-out stays can be invoiced");
        }
        BigDecimal roomCharges = booking.getNightlyTariff()
                .multiply(BigDecimal.valueOf(booking.getNights()))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal foodCharge = zeroIfNull(food);
        BigDecimal serviceCharge = zeroIfNull(additional);
        BigDecimal discountAmount = zeroIfNull(discount);

        BigDecimal subtotal = roomCharges.add(foodCharge).add(serviceCharge).setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = subtotal.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = subtotal.add(tax).subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);
        if (grandTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Discount cannot exceed the invoice total");
        }

        Bill bill = Bill.builder()
                .billNumber(nextBillNumber())
                .booking(booking)
                .guest(booking.getGuest())
                .checkIn(checkInRepository.findByBookingId(booking.getId()).orElse(null))
                .roomCharges(roomCharges)
                .foodCharges(foodCharge)
                .additionalServices(serviceCharge)
                .subtotal(subtotal)
                .taxRate(taxRate)
                .taxAmount(tax)
                .discount(discountAmount)
                .grandTotal(grandTotal)
                .amountPaid(BigDecimal.ZERO)
                .balanceDue(grandTotal)
                .paymentStatus(PaymentStatus.PENDING)
                .generatedAt(LocalDateTime.now())
                .generatedBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .notes(notes)
                .build();

        bill.addLine(BillLine.builder()
                .lineType("ROOM")
                .description("Room " + booking.getRoom().getRoomNumber() + " ("
                        + booking.getRoom().getRoomType().getTypeName() + ") - "
                        + booking.getNights() + " night(s)")
                .quantity(BigDecimal.valueOf(booking.getNights()))
                .unitPrice(booking.getNightlyTariff())
                .lineTotal(roomCharges)
                .build());
        if (foodCharge.compareTo(BigDecimal.ZERO) > 0) {
            bill.addLine(BillLine.builder()
                    .lineType("FOOD")
                    .description("Restaurant and in-room dining")
                    .quantity(BigDecimal.ONE)
                    .unitPrice(foodCharge)
                    .lineTotal(foodCharge)
                    .build());
        }
        if (serviceCharge.compareTo(BigDecimal.ZERO) > 0) {
            bill.addLine(BillLine.builder()
                    .lineType("SERVICE")
                    .description("Additional services")
                    .quantity(BigDecimal.ONE)
                    .unitPrice(serviceCharge)
                    .lineTotal(serviceCharge)
                    .build());
        }
        return billRepository.save(bill);
    }

    // --------------------------------------------------------------- payments

    @Transactional
    public BillingDtos.PaymentResponse addPayment(Long billId, BillingDtos.PaymentRequest request) {
        Bill bill = billRepository.findByIdForUpdate(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + billId));

        // Idempotent retry: the same reference on the same bill is not charged twice.
        if (request.referenceNo() != null && !request.referenceNo().isBlank()) {
            var existing = paymentRepository.findFirstByBillIdAndReferenceNo(billId, request.referenceNo());
            if (existing.isPresent()) {
                return BillingMapper.toResponse(existing.get());
            }
        }

        if (bill.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("This invoice is already fully paid");
        }
        if (bill.getPaymentStatus() == PaymentStatus.REFUNDED) {
            throw new BusinessException("This invoice has been refunded");
        }
        if (request.amount().compareTo(bill.getBalanceDue()) > 0) {
            throw new BusinessException("Payment exceeds the outstanding balance of "
                    + bill.getBalanceDue());
        }

        Payment payment = Payment.builder()
                .bill(bill)
                .amount(request.amount().setScale(2, RoundingMode.HALF_UP))
                .method(request.method())
                .referenceNo(request.referenceNo())
                .notes(request.notes())
                .paidAt(LocalDateTime.now())
                .receivedBy(currentUser.idOrNull() == null ? null : currentUser.entity())
                .build();
        paymentRepository.save(payment);

        BigDecimal paid = bill.getAmountPaid().add(request.amount());
        bill.setAmountPaid(paid);
        bill.setBalanceDue(bill.getGrandTotal().subtract(paid).max(BigDecimal.ZERO));
        bill.setPaymentStatus(bill.getBalanceDue().compareTo(BigDecimal.ZERO) == 0
                ? PaymentStatus.PAID : PaymentStatus.PARTIALLY_PAID);
        billRepository.save(bill);

        auditService.log("PAYMENT_RECORDED", "BILL", bill.getId(),
                "Received " + request.amount() + " via " + request.method());
        return BillingMapper.toResponse(payment);
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    private String nextBillNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String number = "INV-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                    + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT);
            if (billRepository.findByBillNumber(number).isEmpty()) {
                return number;
            }
        }
        throw new ConflictException("Could not allocate an invoice number, please retry");
    }

    @Transactional(readOnly = true)
    public Bill require(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }
}
