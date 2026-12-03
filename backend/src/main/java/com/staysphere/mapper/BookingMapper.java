package com.staysphere.mapper;

import com.staysphere.dto.BookingDtos;
import com.staysphere.entity.Booking;

public final class BookingMapper {

    private BookingMapper() {
    }

    public static BookingDtos.BookingResponse toResponse(Booking b, boolean checkedIn, boolean billed) {
        return new BookingDtos.BookingResponse(
                b.getId(),
                b.getBookingRef(),
                b.getGuest().getId(),
                b.getGuest().getFullName(),
                b.getGuest().getPhone(),
                b.getRoom().getId(),
                b.getRoom().getRoomNumber(),
                b.getRoom().getRoomType().getTypeName(),
                b.getBookingDate(),
                b.getCheckInDate(),
                b.getCheckOutDate(),
                b.getAdults(),
                b.getChildren(),
                b.getStatus(),
                b.getNightlyTariff(),
                b.getNights(),
                b.getTotalAmount(),
                b.getSeasonCode(),
                b.getSpecialRequests(),
                checkedIn,
                billed,
                b.getCreatedAt());
    }
}
