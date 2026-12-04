package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Invoice line, embedded inside {@link Bill}.
 *
 * <p>{@code lineType}, {@code description} and {@code unitPrice} are snapshots: later
 * tariff changes never alter an issued invoice. The id comes from the
 * {@code bill_lines} counter, assigned when the parent bill is first converted.</p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillLine {

    private Long id;

    private String lineType;

    private String description;

    private BigDecimal quantity;

    private BigDecimal unitPrice;

    private BigDecimal lineTotal;
}
