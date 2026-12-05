package tz.co.paysafe.errors;

import java.util.Collections;
import java.util.Map;
import tz.co.paysafe.RateLimit;

/** Any non-2xx response from the API. Subclasses exist for every documented error code. */
public class ApiException extends PaySafeException {
  private static final long serialVersionUID = 1L;

  private final int status;
  private final String code;
  private final String requestId;
  private final String param;
  private final transient Map<String, Object> details;
  private final String docUrl;
  private final Map<String, String> headers;
  private final Integer retryAfter;
  private final transient RateLimit rateLimit;

  public ApiException(
      int status,
      String code,
      String message,
      String requestId,
      String param,
      Map<String, Object> details,
      String docUrl,
      Map<String, String> headers,
      Integer retryAfter,
      RateLimit rateLimit) {
    super(message);
    this.status = status;
    this.code = code;
    this.requestId = requestId;
    this.param = param;
    this.details = details == null ? Collections.emptyMap() : Collections.unmodifiableMap(details);
    this.docUrl = docUrl;
    this.headers = headers == null ? Collections.emptyMap() : Collections.unmodifiableMap(headers);
    this.retryAfter = retryAfter;
    this.rateLimit = rateLimit;
  }

  public int getStatus() {
    return status;
  }

  public String getCode() {
    return code;
  }

  public String getRequestId() {
    return requestId;
  }

  public String getParam() {
    return param;
  }

  public Map<String, Object> getDetails() {
    return details;
  }

  public String getDocUrl() {
    return docUrl;
  }

  public Map<String, String> getHeaders() {
    return headers;
  }

  /** Seconds to wait from Retry-After, or null. */
  public Integer getRetryAfter() {
    return retryAfter;
  }

  public RateLimit getRateLimit() {
    return rateLimit;
  }

  /** Whether the documented retry policy allows retrying with the same idempotency key. */
  public boolean isRetryable() {
    if (status == 429 || status == 503 || "idempotency_in_progress".equals(code)) {
      return true;
    }
    return status >= 500 && !"provider_error".equals(code);
  }

  @Override
  public String toString() {
    return code
        + " ("
        + status
        + ") "
        + getMessage()
        + " ["
        + (requestId == null ? "no request id" : requestId)
        + "]";
  }
}
