package tz.co.paysafe.errors;

import java.util.Map;
import tz.co.paysafe.RateLimit;

public class InsufficientFundsException extends ApiException {
  private static final long serialVersionUID = 1L;

  public InsufficientFundsException(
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

  public Long getAvailable() {
    return number("available");
  }

  public Long getRequested() {
    return number("requested");
  }

  private Long number(String key) {
    Object v = getDetails().get(key);
    return v instanceof Number n ? n.longValue() : null;
  }
}
