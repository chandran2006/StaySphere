package com.staysphere.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/** Room category with its base tariff (table ROOM_TYPES). */
@Entity
@Table(name = "room_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomType {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "room_type_seq")
    @SequenceGenerator(name = "room_type_seq", sequenceName = "seq_room_types", allocationSize = 1)
    @Column(name = "room_type_id")
    private Long id;

    @Column(name = "type_name", nullable = false, unique = true, length = 40)
    private String typeName;

    @Column(length = 300)
    private String description;

    @Column(name = "base_tariff", nullable = false, precision = 12, scale = 2)
    private BigDecimal baseTariff;

    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity;

    @Column(length = 400)
    private String amenities;
}
