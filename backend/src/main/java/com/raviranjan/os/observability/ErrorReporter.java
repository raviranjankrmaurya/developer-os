package com.raviranjan.os.observability;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Where unexpected server errors go.
 *
 * <p>A port rather than a direct call to a vendor SDK: today the implementation logs, and adding
 * Sentry or an equivalent means registering another bean. What matters is that the seam exists and
 * that every 5xx passes through it with enough context to act on.</p>
 */
public interface ErrorReporter {

    void report(Throwable error, HttpServletRequest request);
}
