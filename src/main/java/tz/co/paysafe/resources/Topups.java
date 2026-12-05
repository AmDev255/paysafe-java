package tz.co.paysafe.resources;

import java.util.List;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.models.Topup;
import tz.co.paysafe.params.CreateTopupParams;
import tz.co.paysafe.params.ListParams;

public final class Topups {
  public static final long MIN_AMOUNT = 1000;
  public static final long MAX_AMOUNT = 10_000_000;

  private final PaySafe client;

  public Topups(PaySafe client) {
    this.client = client;
  }

  /**
   * Opens a top-up into your own balance (202 Accepted). An Idempotency-Key is generated when
   * options has none. {@code checkout} is null in the first response; call {@link #get} a moment
   * later to read it.
   */
  public Topup create(CreateTopupParams params, RequestOptions options) {
    Validate.amount(params.getAmount(), MIN_AMOUNT, MAX_AMOUNT, "amount");
    Validate.required(params.getPhone(), "phone");
    Validate.phone(params.getPhone(), "phone");
    Validate.enumValue(params.getCurrency(), "currency", List.of("TZS"));
    Validate.string(params.getReference(), "reference", 1, 120);
    Validate.string(params.getDescription(), "description", 1, 255);
    if (params.getExpiresIn() != null) {
      Validate.amount(params.getExpiresIn().longValue(), 60, 86400, "expires_in");
    }
    ApiResponse r =
        client.send("POST", Resources.path("topups"), null, params, Resources.withKey(options));
    return Resources.decode(r, Topup.class);
  }

  public Topup create(CreateTopupParams params) {
    return create(params, null);
  }

  public Page<Topup> list(ListParams.Simple params, RequestOptions options) {
    ListParams.Simple p = params == null ? new ListParams.Simple() : params;
    ApiResponse r = client.send("GET", Resources.path("topups"), Resources.query(p), null, options);
    return Page.fromResponse(
        r,
        Topup.class,
        cursor -> {
          ListParams.Simple next = new ListParams.Simple().cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<Topup> list(ListParams.Simple params) {
    return list(params, null);
  }

  /** The id is the id of the underlying payment (pay_...). */
  public Topup get(String id, RequestOptions options) {
    ApiResponse r =
        client.send("GET", Resources.path("topups", Validate.id(id, "id")), null, null, options);
    return Resources.decode(r, Topup.class);
  }

  public Topup get(String id) {
    return get(id, null);
  }
}
