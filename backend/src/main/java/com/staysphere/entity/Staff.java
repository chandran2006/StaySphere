package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

/** Operational staff record (collection {@code staff}); optionally linked to a login account. */
@Document(collection = "staff")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Staff implements PersistableDocument {

    @Id
    private Long id;

    private String staffCode;

    private String firstName;

    private String lastName;

    private String phone;

    private String email;

    private String designation;

    private String department;

    private String shift;

    private LocalDate joinedOn;

    private boolean active = true;

    @DBRef
    private User user;

    public String getFullName() {
        return (firstName + " " + lastName).trim();
    }
}
