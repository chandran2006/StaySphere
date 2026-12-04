package com.staysphere.entity;

import com.staysphere.enums.InventoryTxnType;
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

/** Immutable stock movement record (collection {@code inventory_transactions}). */
@Document(collection = "inventory_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryTransaction implements PersistableDocument {

    @Id
    private Long id;

    @DBRef
    private Amenity amenity;

    private InventoryTxnType txnType;

    private BigDecimal quantity;

    private BigDecimal unitCost;

    private BigDecimal balanceAfter;

    private String referenceType;

    private Long referenceId;

    private String notes;

    private String createdBy;

    private LocalDateTime createdAt;

    @Override
    public void beforeSave() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
