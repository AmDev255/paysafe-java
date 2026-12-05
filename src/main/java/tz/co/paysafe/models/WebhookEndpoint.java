package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import tz.co.paysafe.ApiResponse;

/** A webhook endpoint; {@code secret} is only present on the create response. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WebhookEndpoint(
    String id,
    String object,
    boolean livemode,
    String url,
    String description,
    List<String> events,
    String status,
    long failureStreak,
    String disabledReason,
    String disabledAt,
    String createdAt,
    String updatedAt,
    String secret,
    @JsonIgnore ApiResponse lastResponse) {

  public boolean isEnabled() {
    return "ENABLED".equals(status);
  }
}
