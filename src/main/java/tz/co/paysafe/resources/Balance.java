package tz.co.paysafe.resources;

import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.models.BalanceObject;
import tz.co.paysafe.models.Transaction;
import tz.co.paysafe.params.ListParams;

public final class Balance {
  private final PaySafe client;

  public Balance(PaySafe client) {
    this.client = client;
  }

  public BalanceObject get(RequestOptions options) {
    return Resources.decode(
        client.send("GET", Resources.path("balance"), null, null, options), BalanceObject.class);
  }

  public BalanceObject get() {
    return get(null);
  }

  /** Ledger entries, newest first. */
  public Page<Transaction> transactions(ListParams.Simple params, RequestOptions options) {
    ListParams.Simple p = params == null ? new ListParams.Simple() : params;
    ApiResponse r =
        client.send("GET", Resources.path("transactions"), Resources.query(p), null, options);
    return Page.fromResponse(
        r,
        Transaction.class,
        cursor -> {
          ListParams.Simple next = new ListParams.Simple().cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return transactions(next, options);
        });
  }

  public Page<Transaction> transactions(ListParams.Simple params) {
    return transactions(params, null);
  }
}
