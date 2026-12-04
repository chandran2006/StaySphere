package com.staysphere.entity;

import com.staysphere.enums.PurchaseOrderStatus;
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
import java.util.ArrayList;
import java.util.List;

/** Procurement order (collection {@code purchase_orders}). Stock only increases on receiving. */
@Document(collection = "purchase_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrder implements PersistableDocument {

    @Id
    private Long id;

    private String poNumber;

    @DBRef
    private Vendor vendor;

    private LocalDate orderDate;

    private LocalDate expectedDeliveryDate;

    private PurchaseOrderStatus status;

    private BigDecimal totalAmount = BigDecimal.ZERO;

    @DBRef
    private User createdBy;

    @DBRef
    private User approvedBy;

    private LocalDateTime approvedAt;

    private LocalDateTime receivedAt;

    private String notes;

    @Builder.Default
    private List<PurchaseOrderLine> lines = new ArrayList<>();

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
        if (orderDate == null) {
            orderDate = LocalDate.now();
        }
    }

    /** The line id is assigned by {@code MongoLifecycleCallbacks} on first save. */
    public void addLine(PurchaseOrderLine line) {
        lines.add(line);
    }
}
