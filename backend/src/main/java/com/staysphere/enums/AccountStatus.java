package com.staysphere.enums;

/**
 * Lifecycle of a staff login account.
 *
 * <p>Self-registered staff start as {@link #PENDING} and are only able to sign in
 * after an administrator approves them. Accounts created by an administrator
 * start {@link #ACTIVE}.</p>
 */
public enum AccountStatus {
    PENDING,
    ACTIVE,
    REJECTED,
    DISABLED
}
