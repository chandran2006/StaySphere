package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One counter per collection (collection {@code sequences}).
 *
 * <p>{@code _id} is the target collection name (e.g. {@code bookings}), so a
 * single {@code $inc} on that document atomically reserves the next numeric id
 * even when several application instances insert at the same time.</p>
 */
@Document(collection = "sequences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SequenceCounter {

    @Id
    private String id;

    private long value;
}
