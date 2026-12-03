package com.staysphere.demo;

import com.staysphere.dto.BillingDtos;
import com.staysphere.enums.PaymentMethod;
import com.staysphere.enums.PaymentStatus;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.BillingService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoBillingService extends BillingService {

    private static final List<BillingDtos.BillResponse> BILLS;

    static {
        LocalDate today = LocalDate.now();
        BILLS = List.of(
            bill(1L,"INV-20241201-0001",1L,"SS-20241201-0001",1L,"Rahul Sharma",
                    today.minusDays(1),today.plusDays(2),3,"101","Standard",
                    "7500.00","0.00","0.00","7500.00","0.12","900.00","0.00","8400.00","4200.00","4200.00",PaymentStatus.PARTIALLY_PAID,today.atTime(9,0)),
            bill(2L,"INV-20241201-0002",2L,"SS-20241201-0002",2L,"Divya Prakash",
                    today.minusDays(1),today.plusDays(2),3,"102","Standard",
                    "7500.00","0.00","0.00","7500.00","0.12","900.00","0.00","8400.00","0.00","8400.00",PaymentStatus.PENDING,today.atTime(9,5)),
            bill(3L,"INV-20241130-0006",6L,"SS-20241130-0006",6L,"Sneha Iyer",
                    today.minusDays(2),today,2,"501","Premium",
                    "12000.00","0.00","0.00","12000.00","0.12","1440.00","0.00","13440.00","13440.00","0.00",PaymentStatus.PAID,today.atTime(10,5)),
            bill(4L,"INV-20241130-0007",7L,"SS-20241130-0007",7L,"Vikram Nair",
                    today.minusDays(2),today,2,"502","Premium",
                    "12000.00","0.00","0.00","12000.00","0.12","1440.00","0.00","13440.00","13440.00","0.00",PaymentStatus.PAID,today.atTime(10,20))
        );
    }

    public DemoBillingService() {
        super(null, null, null, null, null, null);
    }

    @Override
    public Page<BillingDtos.BillResponse> search(PaymentStatus status, String query, Pageable pageable) {
        List<BillingDtos.BillResponse> filtered = BILLS.stream()
                .filter(b -> status == null || b.paymentStatus() == status)
                .filter(b -> query == null || query.isBlank()
                        || b.guestName().toLowerCase().contains(query.toLowerCase())
                        || b.billNumber().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<BillingDtos.BillResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public BillingDtos.BillResponse get(Long id) {
        return BILLS.stream().filter(b -> b.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Bill not found: " + id));
    }

    @Override
    public BillingDtos.InvoiceResponse invoice(Long billId) {
        BillingDtos.BillResponse bill = get(billId);
        return new BillingDtos.InvoiceResponse(bill.billNumber(),
                "StaySphere Residency, Ooty",
                "Charing Cross, Ooty, The Nilgiris, Tamil Nadu 643001",
                "33STAYS1234F1Z5", bill, payments(billId), LocalDateTime.now());
    }

    @Override
    public List<BillingDtos.PaymentResponse> payments(Long billId) {
        LocalDate today = LocalDate.now();
        if (billId.equals(1L)) {
            return List.of(new BillingDtos.PaymentResponse(1L, 1L, "INV-20241201-0001",
                    new BigDecimal("4200.00"), PaymentMethod.CARD, "DEMO-001",
                    today.atTime(9, 15), "reception", "Partial payment"));
        }
        if (billId.equals(3L)) {
            return List.of(new BillingDtos.PaymentResponse(3L, 3L, "INV-20241130-0006",
                    new BigDecimal("13440.00"), PaymentMethod.CASH, "DEMO-003",
                    today.atTime(10, 5), "reception", "Full payment at checkout"));
        }
        if (billId.equals(4L)) {
            return List.of(new BillingDtos.PaymentResponse(4L, 4L, "INV-20241130-0007",
                    new BigDecimal("13440.00"), PaymentMethod.CARD, "DEMO-004",
                    today.atTime(10, 20), "reception", "Full payment at checkout"));
        }
        return List.of();
    }

    @Override
    public BillingDtos.BillResponse create(BillingDtos.CreateBillRequest request) {
        throw new com.staysphere.exception.BusinessException("Bill creation is not available in demo mode");
    }

    @Override
    public BillingDtos.PaymentResponse addPayment(Long billId, BillingDtos.PaymentRequest request) {
        throw new com.staysphere.exception.BusinessException("Payment recording is not available in demo mode");
    }

    private static BillingDtos.BillResponse bill(Long id, String num, Long bookingId, String bookingRef,
            Long guestId, String guestName, LocalDate ci, LocalDate co, int nights,
            String room, String type, String roomCharges, String food, String services,
            String subtotal, String taxRate, String tax, String discount, String grand,
            String paid, String balance, PaymentStatus status, LocalDateTime generatedAt) {
        return new BillingDtos.BillResponse(id, num, bookingId, bookingRef, guestId, guestName,
                ci, co, nights, room, type,
                new BigDecimal(roomCharges), new BigDecimal(services), new BigDecimal(food),
                new BigDecimal(subtotal), new BigDecimal(taxRate), new BigDecimal(tax),
                new BigDecimal(discount), new BigDecimal(grand),
                new BigDecimal(paid), new BigDecimal(balance), status, generatedAt, List.of());
    }
}
