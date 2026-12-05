package tz.co.paysafe.errors;

import java.util.Map;
import tz.co.paysafe.RateLimit;

public class RateLimitException extends ApiException {
  private static final long serialVersionUID = 1L;

  public RateLimitException(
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
    super(status, code, message, requestId, param, details, docUrl, headers, retryAfter, rateLimit);
  }

  /**
   * The limit that was hit: api:key, api:project, api:ip, api:payments:project or
   * api:refunds:project.
   */
  public String getScope() {
    Object scope = getDetails().get("scope");
    return scope instanceof String s ? s : null;
  }
}
