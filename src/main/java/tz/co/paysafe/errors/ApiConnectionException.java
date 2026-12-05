package tz.co.paysafe.errors;

/** No HTTP response was received (DNS, TLS, socket errors). */
public class ApiConnectionException extends PaySafeException {
  private static final long serialVersionUID = 1L;

  public ApiConnectionException(String message, Throwable cause) {
    super(message, cause);
  }
}
