package tz.co.paysafe.errors;

/** The Wait* helpers gave up; {@link #getLastSeen()} is the last object fetched. */
public class PollingTimeoutException extends PaySafeException {
  private static final long serialVersionUID = 1L;
  private final transient Object lastSeen;

  public PollingTimeoutException(String message, Object lastSeen) {
    super(message);
    this.lastSeen = lastSeen;
  }

  public Object getLastSeen() {
    return lastSeen;
  }
}
