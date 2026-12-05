package tz.co.paysafe.errors;

import java.util.Map;
import tz.co.paysafe.RateLimit;

public class PermissionException extends ApiException {
  private static final long serialVersionUID = 1L;

  public PermissionException(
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

  /** True when the project's IP allowlist rejected the caller. */
  public boolean isIpNotAllowed() {
    Object code = getDetails().get("code");
    return "ip_not_allowed".equals(code) || "ip_allowlist_empty".equals(code);
  }

  /** The address the API saw, when the allowlist rejected the caller. */
  public String getObservedIp() {
    Object ip = getDetails().get("ip");
    return ip instanceof String s ? s : null;
  }
}
