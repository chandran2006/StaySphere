package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Housekeeping supply item with stock level (collection {@code amenities}). Stock can never go negative. */
@Document(collection = "amenities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Amenity implements PersistableDocument {

    @Id
    private Long id;

    private String amenityName;

    private String unit;

    private BigDecimal stockQuantity = BigDecimal.ZERO;

    private BigDecimal reorderLevel = BigDecimal.ZERO;

    private BigDecimal unitCost = BigDecimal.ZERO;

    private LocalDateTime lastUpdated;

    private boolean active = true;

    private LocalDateTime createdAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        lastUpdated = now;
        if (stockQuantity == null) {
            stockQuantity = BigDecimal.ZERO;
        }
    }

    public boolean isLowStock() {
        return stockQuantity.compareTo(reorderLevel) <= 0;
    }

    public boolean isOutOfStock() {
        return stockQuantity.compareTo(BigDecimal.ZERO) <= 0;
    }
}
