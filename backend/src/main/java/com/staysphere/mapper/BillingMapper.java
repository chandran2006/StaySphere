package com.staysphere.mapper;

import com.staysphere.dto.BillingDtos;
import com.staysphere.entity.Bill;
import com.staysphere.entity.BillLine;
import com.staysphere.entity.CheckIn;
import com.staysphere.entity.Payment;

public final class BillingMapper {

    private BillingMapper() {
    }

    public static BillingDtos.BillLineResponse toResponse(BillLine l) {
        return new BillingDtos.BillLineResponse(
                l.getId(),
                l.getLineType(),
                l.getDescription(),
                l.getQuantity(),
                l.getUnitPrice(),
                l.getLineTotal());
    }

    public static BillingDtos.BillResponse toResponse(Bill b) {
        return new BillingDtos.BillResponse(
                b.getId(),
                b.getBillNumber(),
                b.getBooking().getId(),
                b.getBooking().getBookingRef(),
                b.getGuest().getId(),
                b.getGuest().getFullName(),
                b.getBooking().getCheckInDate(),
                b.getBooking().getCheckOutDate(),
                b.getBooking().getNights(),
                b.getBooking().getRoom().getRoomNumber(),
                b.getBooking().getRoom().getRoomType().getTypeName(),
                b.getRoomCharges(),
                b.getAdditionalServices(),
                b.getFoodCharges(),
                b.getSubtotal(),
                b.getTaxRate(),
                b.getTaxAmount(),
                b.getDiscount(),
                b.getGrandTotal(),
                b.getAmountPaid(),
                b.getBalanceDue(),
                b.getPaymentStatus(),
                b.getGeneratedAt(),
                b.getLines().stream().map(BillingMapper::toResponse).toList());
    }

    public static BillingDtos.PaymentResponse toResponse(Payment p) {
        return new BillingDtos.PaymentResponse(
                p.getId(),
                p.getBill().getId(),
                p.getBill().getBillNumber(),
                p.getAmount(),
                p.getMethod(),
                p.getReferenceNo(),
                p.getPaidAt(),
                p.getReceivedBy() == null ? null : p.getReceivedBy().getFullName(),
                p.getNotes());
    }

    public static BillingDtos.CheckInResponse toResponse(CheckIn c) {
        return new BillingDtos.CheckInResponse(
                c.getId(),
                c.getBooking().getId(),
                c.getBooking().getBookingRef(),
                c.getBooking().getGuest().getFullName(),
                c.getBooking().getRoom().getRoomNumber(),
                c.getActualCheckIn(),
                c.getActualCheckOut(),
                c.getStatus().name(),
                c.isIdVerified());
    }
}
