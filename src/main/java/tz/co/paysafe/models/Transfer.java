package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Set;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Transfer(
    String id,
    String object,
    String direction,
    long amount,
    String currency,
    String note,
    String status,
    Party from,
    Party to,
    boolean livemode,
    String createdAt,
    String completedAt,
    @JsonIgnore ApiResponse lastResponse) {

  public static final Set<String> TERMINAL_STATUSES = Set.of("completed", "rejected", "reversed");

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Party(String handle, String name, String organization, boolean verified) {}

  public boolean isTerminal() {
    return TERMINAL_STATUSES.contains(status);
  }
}
