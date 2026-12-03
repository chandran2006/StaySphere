package com.staysphere.dto;

import com.staysphere.enums.PaymentMethod;
import com.staysphere.enums.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class BillingDtos {

    private BillingDtos() {
    }

    public record CreateBillRequest(
            @NotNull(message = "Booking is required") Long bookingId,
            @DecimalMin(value = "0.0", message = "Amount cannot be negative") BigDecimal foodCharges,
            @DecimalMin(value = "0.0", message = "Amount cannot be negative") BigDecimal additionalServices,
            @DecimalMin(value = "0.0", message = "Discount cannot be negative") BigDecimal discount,
            @Size(max = 300) String notes) {
    }

    public record BillLineResponse(
            Long id,
            String lineType,
            String description,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal) {
    }

    public record BillResponse(
            Long id,
            String billNumber,
            Long bookingId,
            String bookingRef,
            Long guestId,
            String guestName,
            LocalDate checkInDate,
            LocalDate checkOutDate,
            Integer nights,
            String roomNumber,
            String roomType,
            BigDecimal roomCharges,
            BigDecimal additionalServices,
            BigDecimal foodCharges,
            BigDecimal subtotal,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal discount,
            BigDecimal grandTotal,
            BigDecimal amountPaid,
            BigDecimal balanceDue,
            PaymentStatus paymentStatus,
            LocalDateTime generatedAt,
            List<BillLineResponse> lines) {
    }

    public record PaymentRequest(
            @NotNull(message = "Amount is required")
            @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
            @NotNull(message = "Payment method is required") PaymentMethod method,
            @Size(max = 60) String referenceNo,
            @Size(max = 300) String notes) {
    }

    public record PaymentResponse(
            Long id,
            Long billId,
            String billNumber,
            BigDecimal amount,
            PaymentMethod method,
            String referenceNo,
            LocalDateTime paidAt,
            String receivedBy,
            String notes) {
    }

    public record CheckInRequest(
            @NotNull(message = "Booking is required") Long bookingId,
            boolean idVerified,
            @Size(max = 300) String notes) {
    }

    public record CheckInResponse(
            Long id,
            Long bookingId,
            String bookingRef,
            String guestName,
            String roomNumber,
            LocalDateTime actualCheckIn,
            LocalDateTime actualCheckOut,
            String status,
            boolean idVerified) {
    }

    public record CheckOutRequest(
            @NotNull(message = "Booking is required") Long bookingId,
            @NotNull(message = "Payment method is required") PaymentMethod method,
            @DecimalMin(value = "0.0") BigDecimal amount,
            @DecimalMin(value = "0.0") BigDecimal discount,
            @DecimalMin(value = "0.0") BigDecimal foodCharges,
            @DecimalMin(value = "0.0") BigDecimal additionalServices,
            @Size(max = 60) String referenceNo,
            @Size(max = 300) String notes) {
    }

    public record CheckOutResponse(
            CheckInResponse checkIn,
            BillResponse bill,
            PaymentResponse payment,
            String housekeepingTask) {
    }

    /** Printable invoice payload (hotel identity + bill + payments). */
    public record InvoiceResponse(
            String invoiceNumber,
            String hotelName,
            String hotelAddress,
            String hotelGstin,
            BillResponse bill,
            List<PaymentResponse> payments,
            LocalDateTime generatedAt) {
    }
}
