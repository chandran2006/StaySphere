package com.staysphere.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** Invoice line item (table BILL_LINES), snapshot of description and price. */
@Entity
@Table(name = "bill_lines")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BillLine {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "bill_line_seq")
    @SequenceGenerator(name = "bill_line_seq", sequenceName = "seq_bill_lines", allocationSize = 1)
    @Column(name = "bill_line_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bill_id", nullable = false)
    private Bill bill;

    @Column(name = "line_type", nullable = false, length = 20)
    private String lineType;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;
}
