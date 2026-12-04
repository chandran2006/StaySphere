package com.staysphere.entity;

import com.staysphere.enums.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Reservation (collection {@code bookings}).
 *
 * <p>Tariff fields are snapshots: {@code nightlyTariff} already includes the seasonal
 * multiplier that applied when the booking was made, so later tariff or season changes
 * never alter historical prices. Guest and room are referenced documents; the overlap
 * rule is enforced under the room lease (see {@code DocumentLockOperations}, or the
 * BOOK_ROOM PL/SQL owner for database-side callers).</p>
 */
@Document(collection = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Booking implements PersistableDocument {

    @Id
    private Long id;

    private String bookingRef;

    @DBRef
    private Guest guest;

    @DBRef
    private Room room;

    @DBRef
    private User bookedBy;

    private LocalDate bookingDate;

    private LocalDate checkInDate;

    private LocalDate checkOutDate;

    private Integer adults;

    private Integer children;

    private BookingStatus status;

    private BigDecimal nightlyTariff;

    private Integer nights;

    private BigDecimal totalAmount;

    private String seasonCode;

    private String specialRequests;

    private LocalDateTime cancelledAt;

    private String cancellationReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }
}
