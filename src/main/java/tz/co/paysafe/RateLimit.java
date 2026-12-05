package tz.co.paysafe;

import java.util.Map;

/** The X-RateLimit-* headers of a response. Components are null when the header was absent. */
public record RateLimit(Long limit, Long remaining, Long reset) {

  static RateLimit fromHeaders(Map<String, String> headers) {
    String limit = headers.get("x-ratelimit-limit");
    String remaining = headers.get("x-ratelimit-remaining");
    String reset = headers.get("x-ratelimit-reset");
    if (limit == null && remaining == null && reset == null) {
      return null;
    }
    return new RateLimit(parse(limit), parse(remaining), parse(reset));
  }

  private static Long parse(String value) {
    if (value == null) {
      return null;
    }
    try {
      return Long.parseLong(value.trim());
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
