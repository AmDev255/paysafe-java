package tz.co.paysafe.errors;

/** Raised before any network call when the request fails local validation. */
public class InvalidRequestException extends PaySafeException {
  private static final long serialVersionUID = 1L;
  private final String param;

  public InvalidRequestException(String message, String param) {
    super(message);
    this.param = param;
  }

  public String getParam() {
    return param;
  }
}
