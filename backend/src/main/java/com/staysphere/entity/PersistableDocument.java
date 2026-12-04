package com.staysphere.entity;

/**
 * Contract for MongoDB documents persisted through Spring Data MongoDB.
 *
 * <p>MongoDB does not provide sequences, and Spring Data only generates an
 * {@code ObjectId}. StaySphere keeps the numeric identifiers the REST API and the
 * frontend already use, so every document gets its id from the atomic counter
 * collection in {@code MongoIdSequence} (see {@code MongoLifecycleCallbacks})
 * before it is written.</p>
 *
 * <p>{@link #beforeSave()} replaces the JPA {@code @PrePersist}/{@code @PreUpdate}
 * callbacks: it sets creation timestamps once, refreshes update timestamps and
 * fills defaults that would otherwise be null.</p>
 */
public interface PersistableDocument {

    Long getId();

    void setId(Long id);

    /** Called before every insert and update; implementations must be idempotent. */
    default void beforeSave() {
    }
}
