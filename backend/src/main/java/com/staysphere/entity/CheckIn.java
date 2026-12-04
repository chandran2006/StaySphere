package com.staysphere.entity;

import com.staysphere.enums.CheckInStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/** Actual arrival/departure record (collection {@code check_ins}). One per booking. */
@Document(collection = "check_ins")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckIn implements PersistableDocument {

    @Id
    private Long id;

    @DBRef
    private Booking booking;

    private LocalDateTime actualCheckIn;

    private LocalDateTime actualCheckOut;

    private CheckInStatus status;

    @DBRef
    private User handledBy;

    private boolean idVerified;

    private String notes;
}
