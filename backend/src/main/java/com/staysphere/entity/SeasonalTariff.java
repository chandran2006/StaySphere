package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/**
 * Configurable season multiplier (collection {@code seasonal_tariffs}).
 *
 * <p>Sample business rules - not statutory rates:
 * Normal 1.00, Summer Peak 1.50, Winter 1.20, Holiday/Festival 1.75.
 * Ranges may wrap the year end (e.g. winter starting in December and ending in February).</p>
 */
@Document(collection = "seasonal_tariffs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeasonalTariff implements PersistableDocument {

    @Id
    private Long id;

    private String seasonCode;

    private String seasonName;

    private Integer startMonth;

    private Integer startDay;

    private Integer endMonth;

    private Integer endDay;

    private BigDecimal multiplier;

    private String description;

    private boolean active = true;

    private Integer displayOrder = 100;
}
