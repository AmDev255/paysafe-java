package tz.co.paysafe;

import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;

/**
 * The raw outcome of a request. Every model carries the one it came from in {@code lastResponse()}.
 *
 * @param status HTTP status
 * @param headers lower-cased header names
 * @param body raw body bytes
 * @param idempotencyKey the Idempotency-Key that was sent, or null
 */
public record ApiResponse(
    int status, Map<String, String> headers, byte[] body, String idempotencyKey) {

  public String requestId() {
    return headers.get("x-request-id");
  }

  public RateLimit rateLimit() {
    return RateLimit.fromHeaders(headers);
  }

  public boolean idempotentReplayed() {
    return "true".equals(headers.get("idempotent-replayed"));
  }

  public String bodyAsString() {
    return new String(body, StandardCharsets.UTF_8);
  }

  /** Seconds from Retry-After, or null when absent. */
  public Integer retryAfter() {
    String value = headers.get("retry-after");
    if (value == null) {
      return null;
    }
    value = value.trim();
    if (value.chars().allMatch(Character::isDigit) && !value.isEmpty()) {
      return Integer.parseInt(value);
    }
    try {
      long at = ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME).toEpochSecond();
      return (int) Math.max(0, at - System.currentTimeMillis() / 1000);
    } catch (DateTimeParseException e) {
      return null;
    }
  }
}
