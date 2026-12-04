package com.staysphere.repository;

import java.util.function.Supplier;

/**
 * Lease-based critical section shared by the repositories that need one.
 *
 * <p>Replaces the Oracle {@code SELECT ... FOR UPDATE} locks
 * ({@code findByIdForUpdate}) used for booking overlap checks, payment postings
 * and purchase-order receiving. The implementation is
 * {@link DocumentLockOperationsImpl}.</p>
 */
public interface DocumentLockOperations {

    /**
     * Runs {@code work} while holding the lease for {@code key}.
     *
     * @param key business key, e.g. {@code room:42} or {@code bill:7}
     */
    <T> T withLock(String key, Supplier<T> work);

    /** Runnable variant of {@link #withLock(String, Supplier)}. */
    void withLock(String key, Runnable work);
}
