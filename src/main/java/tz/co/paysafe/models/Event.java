package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Json;

/** A webhook event; {@code deliveries} is populated by {@code events().get()}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Event(
    String id,
    String object,
    String type,
    String apiVersion,
    boolean livemode,
    long created,
    String createdAt,
    JsonNode data,
    List<Delivery> deliveries,
    @JsonIgnore ApiResponse lastResponse) {

  public static final List<String> TYPES =
      List.of(
          "payment.pending",
          "payment.processing",
          "payment.requires_action",
          "payment.succeeded",
          "payment.failed",
          "payment.expired",
          "payment.cancelled",
          "refund.pending",
          "refund.succeeded",
          "refund.failed",
          "payout.processing",
          "payout.paid",
          "payout.failed",
          "transfer.sent",
          "transfer.received",
          "transfer.in_review",
          "transfer.rejected",
          "transfer.reversed",
          "control_number.partially_paid",
          "control_number.paid",
          "control_number.expired",
          "control_number.cancelled");

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Delivery(
      String id,
      String object,
      String endpointId,
      String eventId,
      long attempt,
      String status,
      boolean isReplay,
      Integer responseStatus,
      String responseBody,
      Long latencyMs,
      String error,
      String scheduledAt,
      String deliveredAt,
      String nextRetryAt) {}

  /** The resource the event is about, as a JSON tree. */
  public JsonNode dataObject() {
    return data == null ? null : data.get("object");
  }

  private <T> Optional<T> as(String prefix, Class<T> type) {
    if (type == null
        || this.type == null
        || !this.type.startsWith(prefix)
        || dataObject() == null) {
      return Optional.empty();
    }
    try {
      return Optional.ofNullable(Json.mapper().treeToValue(dataObject(), type));
    } catch (IOException e) {
      return Optional.empty();
    }
  }

  public Optional<Payment> payment() {
    return as("payment.", Payment.class);
  }

  public Optional<Refund> refund() {
    return as("refund.", Refund.class);
  }

  public Optional<Transfer> transfer() {
    return as("transfer.", Transfer.class);
  }

  public Optional<ControlNumber> controlNumber() {
    return as("control_number.", ControlNumber.class);
  }
}
