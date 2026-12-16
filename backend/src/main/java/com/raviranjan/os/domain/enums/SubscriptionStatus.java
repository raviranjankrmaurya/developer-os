package com.raviranjan.os.domain.enums;

/** Lifecycle of a paid subscription. Access is granted only while ACTIVE. */
public enum SubscriptionStatus {
    ACTIVE,
    PAST_DUE,
    CANCELLED,
    EXPIRED
}
