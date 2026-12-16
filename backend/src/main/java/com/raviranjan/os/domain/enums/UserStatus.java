package com.raviranjan.os.domain.enums;

/** Lifecycle state of a platform user account. */
public enum UserStatus {
    /** Registered, e-mail not yet verified. Cannot sign in. */
    PENDING_VERIFICATION,
    /** Verified and able to sign in. */
    ACTIVE,
    /** Blocked by an administrator. Cannot sign in; data is retained. */
    SUSPENDED,
    /** Soft-deleted by the owner. Cannot sign in; scheduled for hard deletion. */
    DELETED
}
