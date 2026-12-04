package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/** Room category with its base tariff (collection {@code room_types}). */
@Document(collection = "room_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomType implements PersistableDocument {

    @Id
    private Long id;

    private String typeName;

    private String description;

    private BigDecimal baseTariff;

    private Integer maxCapacity;

    private String amenities;
}
