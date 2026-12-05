package tz.co.paysafe.errors;

/** The response body exceeded the SDK's size limit. Never retried. */
public class ResponseTooLargeException extends ApiConnectionException {
  private static final long serialVersionUID = 1L;

  public ResponseTooLargeException() {
    super("Response body exceeds the 16 MB limit", null);
  }
}
