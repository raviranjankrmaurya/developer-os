package com.raviranjan.os.domain.enums;

/**
 * How access was granted. A PURCHASE never expires; a SUBSCRIPTION entitlement lasts as long as
 * the subscription that produced it.
 */
public enum EntitlementSource {
    PURCHASE,
    SUBSCRIPTION
}
