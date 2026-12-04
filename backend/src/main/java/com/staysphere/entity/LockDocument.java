package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Short-lived lease (collection {@code document_locks}).
 *
 * <p>Oracle used {@code SELECT ... FOR UPDATE} to serialise room reservations and
 * payment postings. MongoDB has no row locks, so the same critical sections take a
 * lease on a document whose {@code _id} is the business key (for example
 * {@code room:42}) using an atomic {@code findAndModify}. The lease expires on its
 * own, so a crashed request can never block a room forever.</p>
 */
@Document(collection = "document_locks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LockDocument {

    @Id
    private String id;

    private String owner;

    private Instant expiresAt;
}
