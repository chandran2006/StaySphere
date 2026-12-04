package com.staysphere.entity;

import com.staysphere.enums.RoomStatus;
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

/** Individual sellable room (collection {@code rooms}). 120 documents are seeded initially. */
@Document(collection = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room implements PersistableDocument {

    @Id
    private Long id;

    private String roomNumber;

    @DBRef
    private RoomType roomType;

    private Integer floorNumber;

    private Integer maxCapacity;

    private BigDecimal tariff;

    private RoomStatus status;

    private String notes;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Override
    public void beforeSave() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }
}
