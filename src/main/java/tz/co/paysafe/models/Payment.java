package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;
import java.util.Set;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Payment(
    String id,
    String object,
    String status,
    long amount,
    String currency,
    long amountRefunded,
    long fee,
    long net,
    Customer customer,
    String channel,
    String reference,
    String description,
    String paymentLink,
    Map<String, Object> metadata,
    Failure failure,
    boolean livemode,
    String expiresAt,
    String succeededAt,
    String createdAt,
    String updatedAt,
    @JsonIgnore ApiResponse lastResponse) {

  public static final Set<String> TERMINAL_STATUSES =
      Set.of("succeeded", "failed", "cancelled", "expired", "partially_refunded", "refunded");
  public static final Set<String> SUCCESSFUL_STATUSES =
      Set.of("succeeded", "partially_refunded", "refunded");

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Customer(String phone, String name, String email) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Failure(String code, String message) {}

  public boolean isTerminal() {
    return TERMINAL_STATUSES.contains(status);
  }

  public boolean isSuccessful() {
    return SUCCESSFUL_STATUSES.contains(status);
  }
}
