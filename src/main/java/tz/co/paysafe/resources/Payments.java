package tz.co.paysafe.resources;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.Polling;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.WaitOptions;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.CreatePaymentParams;
import tz.co.paysafe.params.ListPaymentsParams;

public final class Payments {
  public static final long MIN_AMOUNT = 1000;
  public static final long MAX_AMOUNT = 10_000_000;
  public static final List<String> CHANNELS = List.of("mpesa", "tigopesa", "airtel", "halopesa");
  public static final List<String> STATUSES =
      List.of(
          "created",
          "pending",
          "processing",
          "requires_action",
          "succeeded",
          "failed",
          "cancelled",
          "expired",
          "partially_refunded",
          "refunded");

  private final PaySafe client;

  public Payments(PaySafe client) {
    this.client = client;
  }

  /**
   * Starts a mobile-money charge (202 Accepted). An Idempotency-Key is generated when options has
   * none; read it from {@code payment.lastResponse().idempotencyKey()} and persist it before
   * retrying yourself.
   */
  public Payment create(CreatePaymentParams params, RequestOptions options) {
    Validate.amount(params.getAmount(), MIN_AMOUNT, MAX_AMOUNT, "amount");
    Validate.required(params.getCustomer(), "customer");
    Validate.phone(params.getCustomer().getPhone(), "customer.phone");
    Validate.string(params.getCustomer().getName(), "customer.name", 1, 100);
    Validate.string(params.getCustomer().getEmail(), "customer.email", 3, 255);
    Validate.enumValue(params.getCurrency(), "currency", List.of("TZS"));
    Validate.enumValue(params.getChannel(), "channel", CHANNELS);
    Validate.string(params.getReference(), "reference", 1, 120);
    Validate.string(params.getDescription(), "description", 1, 255);
    Validate.metadata(params.getMetadata(), "metadata");
    if (params.getExpiresIn() != null) {
      Validate.amount(params.getExpiresIn().longValue(), 60, 900, "expires_in");
    }
    ApiResponse r =
        client.send("POST", Resources.path("payments"), null, params, Resources.withKey(options));
    return Resources.decode(r, Payment.class);
  }

  public Payment create(CreatePaymentParams params) {
    return create(params, null);
  }

  public Page<Payment> list(ListPaymentsParams params, RequestOptions options) {
    ListPaymentsParams p = params == null ? new ListPaymentsParams() : params;
    Validate.enumValue(p.getStatus(), "status", STATUSES);
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "status", p.getStatus());
    Resources.put(q, "reference", p.getReference());
    Resources.put(q, "customer_phone", p.getCustomerPhone());
    Resources.put(q, "created_gte", p.getCreatedGte());
    Resources.put(q, "created_lte", p.getCreatedLte());
    ApiResponse r = client.send("GET", Resources.path("payments"), q, null, options);
    return Page.fromResponse(r, Payment.class, cursor -> list(copy(p).cursor(cursor), options));
  }

  public Page<Payment> list(ListPaymentsParams params) {
    return list(params, null);
  }

  public Payment get(String id, RequestOptions options) {
    ApiResponse r =
        client.send("GET", Resources.path("payments", Validate.id(id, "id")), null, null, options);
    return Resources.decode(r, Payment.class);
  }

  public Payment get(String id) {
    return get(id, null);
  }

  /**
   * Only payments in created or pending can be cancelled. The API requires an Idempotency-Key here.
   */
  public Payment cancel(String id, String reason, RequestOptions options) {
    Validate.string(reason, "reason", 0, 255);
    Map<String, String> body = reason == null ? Map.of() : Map.of("reason", reason);
    ApiResponse r =
        client.send(
            "POST",
            Resources.path("payments", Validate.id(id, "id"), "cancel"),
            null,
            body,
            Resources.withKey(options));
    return Resources.decode(r, Payment.class);
  }

  public Payment cancel(String id) {
    return cancel(id, null, null);
  }

  /** Polls {@link #get} until the payment is terminal (default every 2 s, up to 2 min). */
  public Payment waitForTerminal(String id, WaitOptions options) {
    Validate.id(id, "id");
    return Polling.poll(
        client,
        () -> get(id),
        Payment::status,
        Payment::isTerminal,
        Duration.ofSeconds(2),
        Duration.ofSeconds(120),
        options,
        "payment " + id);
  }

  public Payment waitForTerminal(String id) {
    return waitForTerminal(id, null);
  }

  private static ListPaymentsParams copy(ListPaymentsParams p) {
    ListPaymentsParams c =
        new ListPaymentsParams()
            .status(p.getStatus())
            .reference(p.getReference())
            .customerPhone(p.getCustomerPhone())
            .createdGte(p.getCreatedGte())
            .createdLte(p.getCreatedLte());
    if (p.getLimit() != null) {
      c.limit(p.getLimit());
    }
    return c;
  }
}
