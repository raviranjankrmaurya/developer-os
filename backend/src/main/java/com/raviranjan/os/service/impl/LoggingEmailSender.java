package com.raviranjan.os.service.impl;

import com.raviranjan.os.service.EmailSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Default transport: writes the message to the application log.
 *
 * <p>This is a deliberate, working default rather than a stub — with one operator and no mail
 * provider configured, the verification and reset links are read from the log. Swap in a provider
 * (Resend, SES, ...) by registering another {@link EmailSender} bean; nothing else changes.</p>
 */
@Service
public class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String to, String subject, String body) {
        log.info("[email] to={} subject={}\n{}", to, subject, body);
    }
}
