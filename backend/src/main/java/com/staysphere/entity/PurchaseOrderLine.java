package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Purchase order line, embedded inside {@link PurchaseOrder}.
 *
 * <p>The amenity id, name and unit are snapshots taken when the order is placed, so
 * receiving still works if the supply item is renamed later.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderLine {

    private Long id;

    private Long amenityId;

    private String amenityName;

    private String unit;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    private BigDecimal lineTotal;

    private BigDecimal receivedQuantity = BigDecimal.ZERO;
}
