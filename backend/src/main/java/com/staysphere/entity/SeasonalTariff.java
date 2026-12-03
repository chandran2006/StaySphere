package com.staysphere.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Configurable season multiplier (table SEASONAL_TARIFFS).
 *
 * <p>Sample business rules - not statutory rates:
 * Normal 1.00, Summer Peak 1.50, Winter 1.20, Holiday/Festival 1.75.
 * Ranges may wrap the year end (e.g. winter starting in December and ending in February).</p>
 */
@Entity
@Table(name = "seasonal_tariffs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeasonalTariff {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "tariff_seq")
    @SequenceGenerator(name = "tariff_seq", sequenceName = "seq_seasonal_tariffs", allocationSize = 1)
    @Column(name = "tariff_id")
    private Long id;

    @Column(name = "season_code", nullable = false, unique = true, length = 30)
    private String seasonCode;

    @Column(name = "season_name", nullable = false, length = 60)
    private String seasonName;

    @Column(name = "start_month", nullable = false)
    private Integer startMonth;

    @Column(name = "start_day", nullable = false)
    private Integer startDay;

    @Column(name = "end_month", nullable = false)
    private Integer endMonth;

    @Column(name = "end_day", nullable = false)
    private Integer endDay;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal multiplier;

    @Column(length = 200)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "display_order", nullable = false)
    private Integer displayOrder = 100;
}
