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
import tz.co.paysafe.models.Refund;
import tz.co.paysafe.params.CreateRefundParams;
import tz.co.paysafe.params.ListRefundsParams;

public final class Refunds {
  public static final List<String> REASONS =
      List.of("requested_by_customer", "duplicate", "fraudulent", "other");
  public static final List<String> STATUSES =
      List.of("pending", "processing", "succeeded", "failed", "rejected");

  private final PaySafe client;

  public Refunds(PaySafe client) {
    this.client = client;
  }

  /** Refunds a succeeded payment (202 Accepted). Omit amount to refund the remaining balance. */
  public Refund create(CreateRefundParams params, RequestOptions options) {
    Validate.id(params.getPayment(), "payment");
    Validate.optionalAmount(params.getAmount(), 1, Long.MAX_VALUE, "amount");
    Validate.enumValue(params.getReason(), "reason", REASONS);
    Validate.metadata(params.getMetadata(), "metadata");
    ApiResponse r =
        client.send("POST", Resources.path("refunds"), null, params, Resources.withKey(options));
    return Resources.decode(r, Refund.class);
  }

  public Refund create(CreateRefundParams params) {
    return create(params, null);
  }

  public Page<Refund> list(ListRefundsParams params, RequestOptions options) {
    ListRefundsParams p = params == null ? new ListRefundsParams() : params;
    Validate.enumValue(p.getStatus(), "status", STATUSES);
    if (p.getPayment() != null) {
      Validate.id(p.getPayment(), "payment");
    }
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "payment", p.getPayment());
    Resources.put(q, "status", p.getStatus());
    ApiResponse r = client.send("GET", Resources.path("refunds"), q, null, options);
    return Page.fromResponse(
        r,
        Refund.class,
        cursor -> {
          ListRefundsParams next =
              new ListRefundsParams().payment(p.getPayment()).status(p.getStatus()).cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<Refund> list(ListRefundsParams params) {
    return list(params, null);
  }

  public Refund get(String id, RequestOptions options) {
    ApiResponse r =
        client.send("GET", Resources.path("refunds", Validate.id(id, "id")), null, null, options);
    return Resources.decode(r, Refund.class);
  }

  public Refund get(String id) {
    return get(id, null);
  }

  public Refund waitForTerminal(String id, WaitOptions options) {
    Validate.id(id, "id");
    return Polling.poll(
        client,
        () -> get(id),
        Refund::status,
        Refund::isTerminal,
        Duration.ofSeconds(1),
        Duration.ofSeconds(60),
        options,
        "refund " + id);
  }

  public Refund waitForTerminal(String id) {
    return waitForTerminal(id, null);
  }
}
