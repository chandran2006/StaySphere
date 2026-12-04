package com.staysphere.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * Creates the unique indexes that replace the Oracle unique constraints.
 *
 * <p>Runs before role/user seeding so duplicates are rejected from the first
 * write. Index creation is best effort: a restricted local deployment that does
 * not support an index logs a warning and the application still starts; Atlas
 * accepts every index below.</p>
 *
 * <p>Only required fields are indexed as unique. The two nullable Oracle unique
 * columns ({@code staff.email}, {@code guests.id_proof_number}) allowed several
 * NULL rows, so their uniqueness is enforced by the service checks and they get a
 * normal lookup index here.</p>
 *
 * <p>No index is created on a {@code @DBRef} sub-path ({@code booking.$id}): MongoDB
 * rejects field paths whose segments start with {@code $}. Those references are
 * looked up through their repository queries and the business rules are guarded by
 * the lease locks instead (one bill per booking, overlap checks).</p>
 */
@Slf4j
@Component
@Order(0)
@Profile("!demo")
@RequiredArgsConstructor
public class MongoIndexInitializer implements ApplicationRunner {

    private static final List<Spec> UNIQUE = List.of(
            new Spec("users", "username"),
            new Spec("users", "email"),
            new Spec("roles", "roleName"),
            new Spec("guests", "email"),
            new Spec("rooms", "roomNumber"),
            new Spec("room_types", "typeName"),
            new Spec("seasonal_tariffs", "seasonCode"),
            new Spec("bookings", "bookingRef"),
            new Spec("bills", "billNumber"),
            new Spec("amenities", "amenityName"),
            new Spec("staff", "staffCode"),
            new Spec("vendors", "vendorName"),
            new Spec("purchase_orders", "poNumber"));

    private static final List<Spec> LOOKUP = List.of(
            new Spec("staff", "email"),
            new Spec("guests", "idProofNumber"),
            new Spec("bookings", "checkInDate"),
            new Spec("bookings", "checkOutDate"),
            new Spec("audit_logs", "createdAt"),
            new Spec("payments", "paidAt"),
            new Spec("maintenance_requests", "reportedAt"),
            new Spec("inventory_transactions", "createdAt"),
            new Spec("housekeeping_tasks", "createdAt"));

    private final MongoTemplate mongoTemplate;

    @Override
    public void run(ApplicationArguments args) {
        UNIQUE.forEach(spec -> create(spec, true));
        LOOKUP.forEach(spec -> create(spec, false));
        expireResetTokens();
    }

    /** Reset tokens are single-use and short lived; let MongoDB remove them. */
    private void expireResetTokens() {
        try {
            mongoTemplate.indexOps("password_reset_tokens").ensureIndex(
                    new Index().on("expiresAt", Sort.Direction.ASC).expire(Duration.ofMinutes(45)));
        } catch (RuntimeException ex) {
            log.warn("Could not create the password reset token TTL index: {}", ex.getMessage());
        }
    }

    private void create(Spec spec, boolean unique) {
        Index index = new Index().on(spec.field(), Sort.Direction.ASC);
        if (unique) {
            index = index.unique();
        }
        try {
            IndexOperations operations = mongoTemplate.indexOps(spec.collection());
            operations.ensureIndex(index);
        } catch (RuntimeException ex) {
            log.warn("Could not create index {} on {}: {}", spec.field(), spec.collection(),
                    ex.getMessage());
        }
    }

    /** One index definition. */
    private record Spec(String collection, String field) {
    }
}
