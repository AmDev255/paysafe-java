package tz.co.paysafe.resources;

import java.time.Duration;
import java.util.List;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.Polling;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.WaitOptions;
import tz.co.paysafe.models.Transfer;
import tz.co.paysafe.params.CreateTransferParams;
import tz.co.paysafe.params.ListParams;

public final class Transfers {
  private final PaySafe client;

  public Transfers(PaySafe client) {
    this.client = client;
  }

  /** Moves money from this project's available balance to another PaySafe project (201). */
  public Transfer create(CreateTransferParams params, RequestOptions options) {
    Validate.required(params.getTo(), "to");
    Validate.string(params.getTo(), "to", 3, 31);
    Validate.amount(params.getAmount(), 1, Long.MAX_VALUE, "amount");
    Validate.enumValue(params.getCurrency(), "currency", List.of("TZS"));
    Validate.string(params.getNote(), "note", 0, 140);
    ApiResponse r =
        client.send("POST", Resources.path("transfers"), null, params, Resources.withKey(options));
    return Resources.decode(r, Transfer.class);
  }

  public Transfer create(CreateTransferParams params) {
    return create(params, null);
  }

  public Page<Transfer> list(ListParams.Simple params, RequestOptions options) {
    ListParams.Simple p = params == null ? new ListParams.Simple() : params;
    ApiResponse r =
        client.send("GET", Resources.path("transfers"), Resources.query(p), null, options);
    return Page.fromResponse(
        r,
        Transfer.class,
        cursor -> {
          ListParams.Simple next = new ListParams.Simple().cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<Transfer> list(ListParams.Simple params) {
    return list(params, null);
  }

  public Transfer get(String id, RequestOptions options) {
    return Resources.decode(
        client.send("GET", Resources.path("transfers", Validate.id(id, "id")), null, null, options),
        Transfer.class);
  }

  public Transfer get(String id) {
    return get(id, null);
  }

  public Transfer waitForTerminal(String id, WaitOptions options) {
    Validate.id(id, "id");
    return Polling.poll(
        client,
        () -> get(id),
        Transfer::status,
        Transfer::isTerminal,
        Duration.ofSeconds(2),
        Duration.ofSeconds(120),
        options,
        "transfer " + id);
  }

  public Transfer waitForTerminal(String id) {
    return waitForTerminal(id, null);
  }
}
