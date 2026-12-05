package tz.co.paysafe;

import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import tz.co.paysafe.errors.InvalidRequestException;

/** Per-call options. Immutable; build with {@link #builder()}. */
public final class RequestOptions {
  private final String idempotencyKey;
  private final String requestId;
  private final Duration timeout;
  private final Integer maxRetries;
  private final Map<String, String> headers;

  private RequestOptions(Builder b) {
    this.idempotencyKey = b.idempotencyKey;
    this.requestId = b.requestId;
    this.timeout = b.timeout;
    this.maxRetries = b.maxRetries;
    this.headers = Collections.unmodifiableMap(new HashMap<>(b.headers));
    if (idempotencyKey != null) {
      Validate.idempotencyKey(idempotencyKey);
    }
    if (requestId != null) {
      Validate.requestId(requestId);
    }
    if (maxRetries != null && maxRetries < 0) {
      throw new InvalidRequestException("maxRetries must be zero or more", null);
    }
    if (timeout != null && (timeout.isZero() || timeout.isNegative())) {
      throw new InvalidRequestException("timeout must be positive", null);
    }
    Validate.headers(headers);
  }

  public static Builder builder() {
    return new Builder();
  }

  public static RequestOptions idempotencyKey(String key) {
    return builder().idempotencyKey(key).build();
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public String getRequestId() {
    return requestId;
  }

  public Duration getTimeout() {
    return timeout;
  }

  public Integer getMaxRetries() {
    return maxRetries;
  }

  public Map<String, String> getHeaders() {
    return headers;
  }

  RequestOptions withGeneratedKeyIfMissing() {
    if (idempotencyKey != null) {
      return this;
    }
    return toBuilder().idempotencyKey(UUID.randomUUID().toString()).build();
  }

  static RequestOptions orDefault(RequestOptions options) {
    return options == null ? builder().build() : options;
  }

  public Builder toBuilder() {
    Builder b = new Builder();
    b.idempotencyKey = idempotencyKey;
    b.requestId = requestId;
    b.timeout = timeout;
    b.maxRetries = maxRetries;
    b.headers.putAll(headers);
    return b;
  }

  public static final class Builder {
    private String idempotencyKey;
    private String requestId;
    private Duration timeout;
    private Integer maxRetries;
    private final Map<String, String> headers = new HashMap<>();

    /** Required for payments, refunds and transfers; generated when omitted. */
    public Builder idempotencyKey(String key) {
      this.idempotencyKey = key;
      return this;
    }

    /** Your own correlation id, 8 to 64 characters of A-Z a-z 0-9 . _ - */
    public Builder requestId(String id) {
      this.requestId = id;
      return this;
    }

    /** Per-attempt timeout for this call. */
    public Builder timeout(Duration timeout) {
      this.timeout = timeout;
      return this;
    }

    /** Retries after the first attempt for this call only. */
    public Builder maxRetries(int maxRetries) {
      this.maxRetries = maxRetries;
      return this;
    }

    /** Extra header. Authorization, Host and framing headers cannot be set. */
    public Builder header(String name, String value) {
      this.headers.put(name, value);
      return this;
    }

    public RequestOptions build() {
      return new RequestOptions(this);
    }
  }
}
