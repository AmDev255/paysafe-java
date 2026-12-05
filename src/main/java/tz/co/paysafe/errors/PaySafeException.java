package tz.co.paysafe.errors;

/** Base class for every exception raised by this SDK. */
public class PaySafeException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public PaySafeException(String message) {
    super(message);
  }

  public PaySafeException(String message, Throwable cause) {
    super(message, cause);
  }
}
