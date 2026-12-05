package tz.co.paysafe;

import java.time.Duration;

/**
 * One HTTP attempt. Never contains the key or any body. {@code status} is null when no response
 * arrived.
 */
public record LogRecord(
    String method,
    String path,
    Integer status,
    int attempt,
    Duration duration,
    String requestId,
    String error) {}
