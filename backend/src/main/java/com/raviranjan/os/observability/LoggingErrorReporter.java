package com.raviranjan.os.observability;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Default reporter: one structured log line, with the request id already in the MDC. */
@Component
public class LoggingErrorReporter implements ErrorReporter {

    private static final Logger log = LoggerFactory.getLogger("com.raviranjan.os.errors");

    @Override
    public void report(Throwable error, HttpServletRequest request) {
        String method = request == null ? "-" : request.getMethod();
        String path = request == null ? "-" : request.getRequestURI();
        log.error("unhandled_error method={} path={} type={} message={}",
                method, path, error.getClass().getSimpleName(), error.getMessage(), error);
    }
}
