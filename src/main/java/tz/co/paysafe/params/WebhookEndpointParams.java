package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Optional;

/**
 * Used for both create (url required) and update (every field optional; status ENABLED or
 * DISABLED).
 */
@JsonInclude(JsonInclude.Include.NON_ABSENT)
public final class WebhookEndpointParams {
  private String url;
  private Optional<String> description;
  private List<String> events;
  private String status;

  public static WebhookEndpointParams of(String url) {
    return new WebhookEndpointParams().url(url);
  }

  public WebhookEndpointParams url(String v) {
    this.url = v;
    return this;
  }

  public WebhookEndpointParams description(String v) {
    this.description = Optional.ofNullable(v);
    return this;
  }

  public WebhookEndpointParams clearDescription() {
    this.description = Optional.empty();
    return this;
  }

  /** Event types, or ["*"] for everything. */
  public WebhookEndpointParams events(List<String> v) {
    this.events = v;
    return this;
  }

  public WebhookEndpointParams status(String v) {
    this.status = v;
    return this;
  }

  public String getUrl() {
    return url;
  }

  public Optional<String> getDescription() {
    return description;
  }

  public List<String> getEvents() {
    return events;
  }

  public String getStatus() {
    return status;
  }
}
