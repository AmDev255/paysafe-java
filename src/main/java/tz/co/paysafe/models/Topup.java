package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tz.co.paysafe.ApiResponse;

/**
 * A payment into your own project balance. Its id is the id of the underlying payment (pay_...).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Topup(
    String id,
    String object,
    String status,
    long amount,
    String currency,
    Long fee,
    Long net,
    String phone,
    boolean prompt,
    Checkout checkout,
    String reference,
    String description,
    Payment.Failure failure,
    boolean livemode,
    String expiresAt,
    String succeededAt,
    String createdAt,
    String updatedAt,
    @JsonIgnore ApiResponse lastResponse) {

  /** Ways to pay; null in the first response and filled a moment later. Any value can be null. */
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Checkout(String payToken, String qr, String url) {}

  public boolean isTerminal() {
    return Payment.TERMINAL_STATUSES.contains(status);
  }

  public boolean isSuccessful() {
    return Payment.SUCCESSFUL_STATUSES.contains(status);
  }
}
