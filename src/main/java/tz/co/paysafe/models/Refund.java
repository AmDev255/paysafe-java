package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;
import java.util.Set;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Refund(
    String id,
    String object,
    String payment,
    long amount,
    String currency,
    String status,
    String reason,
    String failureReason,
    Map<String, Object> metadata,
    String createdAt,
    String completedAt,
    @JsonIgnore ApiResponse lastResponse) {

  public static final Set<String> TERMINAL_STATUSES = Set.of("succeeded", "failed", "rejected");

  public boolean isTerminal() {
    return TERMINAL_STATUSES.contains(status);
  }

  public boolean isSuccessful() {
    return "succeeded".equals(status);
  }
}
