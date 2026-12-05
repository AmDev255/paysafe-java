package tz.co.paysafe.errors;

public class ConfigurationException extends PaySafeException {
  private static final long serialVersionUID = 1L;

  public ConfigurationException(String message) {
    super(message);
  }
}
