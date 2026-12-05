package tz.co.paysafe.resources;

import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.models.Customer;
import tz.co.paysafe.params.ListCustomersParams;

public final class Customers {
  private final PaySafe client;

  public Customers(PaySafe client) {
    this.client = client;
  }

  public Page<Customer> list(ListCustomersParams params, RequestOptions options) {
    ListCustomersParams p = params == null ? new ListCustomersParams() : params;
    Validate.string(p.getSearch(), "search", 0, 120);
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "search", p.getSearch());
    ApiResponse r = client.send("GET", Resources.path("customers"), q, null, options);
    return Page.fromResponse(
        r,
        Customer.class,
        cursor -> {
          ListCustomersParams next = new ListCustomersParams().search(p.getSearch()).cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<Customer> list(ListCustomersParams params) {
    return list(params, null);
  }

  public Customer get(String id, RequestOptions options) {
    return Resources.decode(
        client.send("GET", Resources.path("customers", Validate.id(id, "id")), null, null, options),
        Customer.class);
  }

  public Customer get(String id) {
    return get(id, null);
  }
}
