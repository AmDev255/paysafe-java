package tz.co.paysafe.errors;

import java.util.Map;
import tz.co.paysafe.RateLimit;

public class InvalidStateException extends ConflictException {
  private static final long serialVersionUID = 1L;

  public InvalidStateException(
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
}
