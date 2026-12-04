package com.staysphere.repository;

import com.staysphere.entity.LockDocument;
import com.staysphere.exception.ConflictException;
import org.springframework.context.annotation.Profile;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Lease implementation of {@link DocumentLockOperations}.
 *
 * <p>Acquisition is a single atomic {@code findAndModify} that only matches a free
 * or expired lease; a concurrent caller either receives the document (it won the
 * race) or hits the duplicate {@code _id} from the upsert and retries. This gives
 * the same "one writer at a time per room/bill" guarantee as the Oracle row lock
 * without requiring multi-document transactions (which the Atlas free tier does
 * not offer).</p>
 */
@Component
@Profile("!demo")
@RequiredArgsConstructor
public class DocumentLockOperationsImpl implements DocumentLockOperations {

    private static final Duration LEASE = Duration.ofSeconds(20);
    private static final Duration PATIENCE = Duration.ofSeconds(5);
    private static final long RETRY_MILLIS = 25L;

    private final MongoTemplate mongoTemplate;

    @Override
    public <T> T withLock(String key, Supplier<T> work) {
        String owner = UUID.randomUUID().toString();
        acquire(key, owner);
        try {
            return work.get();
        } finally {
            release(key, owner);
        }
    }

    @Override
    public void withLock(String key, Runnable work) {
        withLock(key, () -> {
            work.run();
            return Boolean.TRUE;
        });
    }

    private void acquire(String key, String owner) {
        long deadline = System.currentTimeMillis() + PATIENCE.toMillis();
        while (true) {
            Instant now = Instant.now();
            Query free = Query.query(new Criteria().andOperator(
                    Criteria.where("_id").is(key),
                    new Criteria().orOperator(
                            Criteria.where("expiresAt").lt(now),
                            Criteria.where("owner").is(owner))));
            Update take = new Update()
                    .set("owner", owner)
                    .set("expiresAt", now.plus(LEASE));
            try {
                LockDocument locked = mongoTemplate.findAndModify(free, take,
                        FindAndModifyOptions.options().upsert(true).returnNew(true),
                        LockDocument.class);
                if (locked != null && owner.equals(locked.getOwner())) {
                    return;
                }
            } catch (DuplicateKeyException heldByAnotherRequest) {
                // The lease exists and is still valid: retry until it expires.
            }
            if (System.currentTimeMillis() > deadline) {
                throw new ConflictException(
                        "This record is being updated by another request. Please retry.");
            }
            try {
                Thread.sleep(RETRY_MILLIS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new ConflictException("Interrupted while waiting for a lock on " + key);
            }
        }
    }

    private void release(String key, String owner) {
        mongoTemplate.remove(Query.query(Criteria.where("_id").is(key).and("owner").is(owner)),
                LockDocument.class);
    }
}
