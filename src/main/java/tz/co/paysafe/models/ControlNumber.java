package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tz.co.paysafe.ApiResponse;

/** A control number; {@code entries} is only populated by {@code controlNumbers().get()}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ControlNumber(
    String id,
    String object,
    String number,
    String formatted,
    String batch,
    String customer,
    Payer payer,
    String title,
    String description,
    String reference,
    String paymentType,
    String mode,
    long amount,
    long paidAmount,
    long balance,
    long progressPercent,
    String currency,
    long paymentCount,
    String status,
    String paymentStatus,
    String notes,
    Map<String, Object> metadata,
    String issuedAt,
    String expiresAt,
    String paidAt,
    String lastPaidAt,
    String cancelledAt,
    String cancelReason,
    String payUrl,
    boolean livemode,
    String image,
    String imageUrl,
    String createdAt,
    List<Entry> entries,
    @JsonIgnore ApiResponse lastResponse) {

  public static final Set<String> TERMINAL_STATUSES = Set.of("paid", "expired", "cancelled");

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Payer(String name, String phone, String email, String reference) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Entry(
      String id,
      String object,
      String controlNumber,
      String source,
      String payment,
      long amount,
      String currency,
      String method,
      String providerReference,
      String paidAt,
      String status,
      String receiptNumber,
      String recordedBy,
      String verifiedBy,
      String verifiedAt,
      String rejectedAt,
      String rejectReason,
      String reversedAt,
      String reverseReason,
      String note,
      String createdAt) {}

  public boolean isTerminal() {
    return TERMINAL_STATUSES.contains(status);
  }
}
