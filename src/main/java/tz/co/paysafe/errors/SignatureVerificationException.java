package tz.co.paysafe.errors;

/** A webhook delivery failed verification. The message never includes the secret. */
public class SignatureVerificationException extends PaySafeException {
  private static final long serialVersionUID = 1L;

  public static final String MISSING_HEADER = "missing_header";
  public static final String MALFORMED_HEADER = "malformed_header";
  public static final String TIMESTAMP_OUTSIDE_TOLERANCE = "timestamp_outside_tolerance";
  public static final String SIGNATURE_MISMATCH = "signature_mismatch";
  public static final String INVALID_PAYLOAD = "invalid_payload";

  private final String reason;

  public SignatureVerificationException(String reason, String message) {
    super(message);
    this.reason = reason;
  }

  public String getReason() {
    return reason;
  }
}
