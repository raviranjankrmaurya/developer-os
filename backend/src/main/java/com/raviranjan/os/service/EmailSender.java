package com.raviranjan.os.service;

/**
 * Outbound transactional e-mail. Implementations must never throw into the caller's transaction:
 * a failed send must not roll back a registration, and must not leak whether an address exists.
 */
public interface EmailSender {

    void send(String to, String subject, String body);
}
