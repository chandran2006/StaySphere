package com.staysphere.entity;

import com.staysphere.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Invoice header (collection {@code bills}). One bill per booking - enforced by a unique
 * index on {@code booking.$id}. Lines are embedded documents: an invoice is always read
 * and written as a whole, so they are stored inside the bill.
 */
@Document(collection = "bills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bill implements PersistableDocument {

    @Id
    private Long id;

    private String billNumber;

    @DBRef
    private Booking booking;

    @DBRef
    private Guest guest;

    @DBRef
    private CheckIn checkIn;

    private BigDecimal roomCharges = BigDecimal.ZERO;

    private BigDecimal additionalServices = BigDecimal.ZERO;

    private BigDecimal foodCharges = BigDecimal.ZERO;

    private BigDecimal subtotal = BigDecimal.ZERO;

    private BigDecimal taxRate = BigDecimal.ZERO;

    private BigDecimal taxAmount = BigDecimal.ZERO;

    private BigDecimal discount = BigDecimal.ZERO;

    private BigDecimal grandTotal = BigDecimal.ZERO;

    private BigDecimal amountPaid = BigDecimal.ZERO;

    private BigDecimal balanceDue = BigDecimal.ZERO;

    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    private LocalDateTime generatedAt;

    @DBRef
    private User generatedBy;

    private String notes;

    @Builder.Default
    private List<BillLine> lines = new ArrayList<>();

    @Override
    public void beforeSave() {
        if (generatedAt == null) {
            generatedAt = LocalDateTime.now();
        }
    }

    /** The line id is assigned by {@code MongoLifecycleCallbacks} on first save. */
    public void addLine(BillLine line) {
        lines.add(line);
    }
}
