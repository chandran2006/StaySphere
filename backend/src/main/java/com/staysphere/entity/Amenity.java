package com.staysphere.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Housekeeping supply item with stock level (table AMENITIES). Stock can never go negative. */
@Entity
@Table(name = "amenities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Amenity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "amenity_seq")
    @SequenceGenerator(name = "amenity_seq", sequenceName = "seq_amenities", allocationSize = 1)
    @Column(name = "amenity_id")
    private Long id;

    @Column(name = "amenity_name", nullable = false, unique = true, length = 80)
    private String amenityName;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "stock_quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal stockQuantity = BigDecimal.ZERO;

    @Column(name = "reorder_level", nullable = false, precision = 12, scale = 2)
    private BigDecimal reorderLevel = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        lastUpdated = now;
        if (stockQuantity == null) stockQuantity = BigDecimal.ZERO;
    }

    public boolean isLowStock() {
        return stockQuantity.compareTo(reorderLevel) <= 0;
    }

    public boolean isOutOfStock() {
        return stockQuantity.compareTo(BigDecimal.ZERO) <= 0;
    }
}
