package com.raviranjan.os.domain.enums;

/** A transaction is only fulfilled after a verified webhook, never on a redirect. */
public enum TransactionStatus {
    PENDING,
    PAID,
    FAILED,
    REFUNDED
}
