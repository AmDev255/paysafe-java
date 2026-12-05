package tz.co.paysafe;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import tz.co.paysafe.errors.InvalidRequestException;

/** Input checks applied before any request leaves the process. */
public final class Validate {
  public static final int MAX_BODY_BYTES = 65536;
  public static final int MAX_METADATA_BYTES = 8192;

  private static final Pattern ID = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
  private static final Pattern HEADER_NAME = Pattern.compile("^[A-Za-z0-9-]{1,100}$");
  private static final Pattern REQUEST_ID = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
  private static final Pattern PHONE = Pattern.compile("^\\+255[0-9]{9}$");
  private static final Pattern QUERY_KEY = Pattern.compile("^[A-Za-z0-9_]{1,40}$");
  private static final Pattern DATE_TIME =
      Pattern.compile(
          "^\\d{4}-\\d{2}-\\d{2}(T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:\\d{2}))?$");
  private static final Set<String> PROTECTED_HEADERS =
      Set.of("authorization", "host", "content-length", "transfer-encoding", "connection");
  private static final Set<String> LOOPBACK =
      Set.of("localhost", "127.0.0.1", "::1", "[::1]", "host.docker.internal");

  private Validate() {}

  public static boolean hasControl(String s, boolean allowTab) {
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == 0x7F || (c < 0x20 && !(allowTab && c == '\t'))) {
        return true;
      }
    }
    return false;
  }

  public static void idempotencyKey(String key) {
    boolean ok = key.length() >= 1 && key.length() <= 255;
    for (int i = 0; ok && i < key.length(); i++) {
      char c = key.charAt(i);
      ok = c >= 0x20 && c <= 0x7E;
    }
    if (!ok) {
      throw new InvalidRequestException(
          "Idempotency-Key must be 1 to 255 printable ASCII characters", null);
    }
  }

  public static void requestId(String id) {
    if (!REQUEST_ID.matcher(id).matches()) {
      throw new InvalidRequestException(
          "X-Request-ID must be 8 to 64 characters of A-Z a-z 0-9 . _ -", null);
    }
  }

  /** Identifiers go into URL paths; anything outside the id alphabet is rejected. */
  public static String id(String value, String name) {
    if (value == null || !ID.matcher(value).matches()) {
      throw new InvalidRequestException(
          name + " must be 1 to 64 characters of A-Z a-z 0-9 _ -", name);
    }
    return value;
  }

  public static void headers(Map<String, String> headers) {
    for (Map.Entry<String, String> e : headers.entrySet()) {
      if (e.getKey() == null || !HEADER_NAME.matcher(e.getKey()).matches()) {
        throw new InvalidRequestException(
            "Header names may only contain letters, digits and dashes", null);
      }
      if (PROTECTED_HEADERS.contains(e.getKey().toLowerCase(Locale.ROOT))) {
        throw new InvalidRequestException(
            "The " + e.getKey() + " header cannot be overridden", null);
      }
      String v = e.getValue();
      if (v == null || v.length() > 4096 || hasControl(v, true)) {
        throw new InvalidRequestException("Header " + e.getKey() + " has an invalid value", null);
      }
    }
  }

  public static void required(Object value, String field) {
    if (value == null || (value instanceof String s && s.isEmpty())) {
      throw new InvalidRequestException(field + " is required", field);
    }
  }

  public static void phone(String phone, String field) {
    if (phone == null || !PHONE.matcher(phone).matches()) {
      throw new InvalidRequestException(
          field + " must be an E.164 Tanzanian number (+255 followed by nine digits)", field);
    }
  }

  public static void amount(Long value, long min, long max, String field) {
    if (value == null || value < min || value > max) {
      throw new InvalidRequestException(
          field + " must be an integer between " + min + " and " + max, field);
    }
  }

  public static void optionalAmount(Long value, long min, long max, String field) {
    if (value != null) {
      amount(value, min, max, field);
    }
  }

  public static void enumValue(String value, String field, List<String> allowed) {
    if (value != null && !allowed.contains(value)) {
      throw new InvalidRequestException(
          field + " must be one of " + String.join(", ", allowed), field);
    }
  }

  public static void string(String value, String field, int min, int max) {
    if (value == null) {
      return;
    }
    int n = value.codePointCount(0, value.length());
    if (n < min || n > max || hasControl(value, true)) {
      throw new InvalidRequestException(
          field + " must be a string of " + min + " to " + max + " characters", field);
    }
  }

  public static void metadata(Map<String, Object> metadata, String field) {
    if (metadata == null) {
      return;
    }
    byte[] encoded = Json.encodeBytes(metadata);
    if (encoded.length > MAX_METADATA_BYTES) {
      throw new InvalidRequestException(
          field + " must encode to at most " + MAX_METADATA_BYTES + " bytes of JSON", field);
    }
  }

  public static boolean isLoopback(String host) {
    return host != null && LOOPBACK.contains(host.toLowerCase(Locale.ROOT));
  }

  public static void url(String value, String field, int maxLength) {
    if (value == null) {
      return;
    }
    if (value.length() > maxLength
        || value.chars().anyMatch(Character::isWhitespace)
        || hasControl(value, false)) {
      throw new InvalidRequestException(
          field + " must be a URL of at most " + maxLength + " characters", field);
    }
    URI uri;
    try {
      uri = new URI(value);
    } catch (URISyntaxException e) {
      throw new InvalidRequestException(field + " must be an absolute URL", field);
    }
    if (uri.getScheme() == null || uri.getHost() == null) {
      throw new InvalidRequestException(field + " must be an absolute URL", field);
    }
    String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
    if (!scheme.equals("https") && !(scheme.equals("http") && isLoopback(uri.getHost()))) {
      throw new InvalidRequestException(field + " must use https", field);
    }
  }

  public static void limit(Integer limit) {
    if (limit != null && (limit < 1 || limit > 100)) {
      throw new InvalidRequestException("limit must be an integer between 1 and 100", "limit");
    }
  }

  public static void cursor(String cursor) {
    if (cursor == null) {
      return;
    }
    boolean ok = !cursor.isEmpty() && cursor.length() <= 200;
    for (int i = 0; ok && i < cursor.length(); i++) {
      char c = cursor.charAt(i);
      ok = c >= 0x21 && c <= 0x7E;
    }
    if (!ok) {
      throw new InvalidRequestException(
          "cursor must be an opaque value returned by a previous list call", "cursor");
    }
  }

  public static void queryValue(String key, String value) {
    if (!QUERY_KEY.matcher(key).matches()) {
      throw new InvalidRequestException("Query parameter names must be alphanumeric", null);
    }
    if (value.length() > 500 || hasControl(value, false)) {
      throw new InvalidRequestException(key + " has an invalid value", key);
    }
  }

  public static void bodySize(byte[] body) {
    if (body.length > MAX_BODY_BYTES) {
      throw new InvalidRequestException(
          "Request body exceeds the " + MAX_BODY_BYTES + " byte limit", null);
    }
  }

  public static void dateString(String value, String field) {
    if (value != null && !DATE_TIME.matcher(value).matches()) {
      throw new InvalidRequestException(
          field + " must be an RFC 3339 timestamp or a YYYY-MM-DD date", field);
    }
  }

  public static int utf8Length(String s) {
    return s.getBytes(StandardCharsets.UTF_8).length;
  }
}
