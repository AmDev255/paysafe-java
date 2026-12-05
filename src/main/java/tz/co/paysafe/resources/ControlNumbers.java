package tz.co.paysafe.resources;

import java.util.List;
import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.errors.InvalidRequestException;
import tz.co.paysafe.models.ControlNumber;
import tz.co.paysafe.params.CreateControlNumberParams;
import tz.co.paysafe.params.ListControlNumbersParams;

public final class ControlNumbers {
  public static final long MAX_AMOUNT = 1_000_000_000_000L;
  public static final List<String> STATUSES = List.of("active", "paid", "expired", "cancelled");
  public static final List<String> STATES = List.of("unpaid", "partial", "paid", "overdue");
  public static final List<String> MODES = List.of("full", "instalment");

  private final PaySafe client;

  public ControlNumbers(PaySafe client) {
    this.client = client;
  }

  /**
   * Issues a 12-digit pay-by-reference number (201). The number itself is assigned by the server.
   */
  public ControlNumber create(CreateControlNumberParams params, RequestOptions options) {
    Validate.required(params.getPayerName(), "payer_name");
    Validate.required(params.getTitle(), "title");
    Validate.string(params.getPayerName(), "payer_name", 1, 120);
    Validate.string(params.getPayerPhone(), "payer_phone", 0, 20);
    Validate.string(params.getPayerEmail(), "payer_email", 0, 255);
    Validate.string(params.getPayerReference(), "payer_reference", 0, 120);
    Validate.string(params.getTitle(), "title", 1, 150);
    Validate.string(params.getDescription(), "description", 0, 500);
    Validate.string(params.getReference(), "reference", 0, 120);
    Validate.string(params.getPaymentType(), "payment_type", 0, 60);
    Validate.string(params.getNotes(), "notes", 0, 1000);
    Validate.string(params.getImage(), "image", 0, 240);
    Validate.enumValue(params.getMode(), "mode", MODES);
    Validate.enumValue(params.getCurrency(), "currency", List.of("TZS"));
    Validate.amount(params.getAmount(), 1, MAX_AMOUNT, "amount");
    Validate.metadata(params.getMetadata(), "metadata");
    Validate.dateString(params.getExpiresAt(), "expires_at");
    if (params.getInstalments() != null) {
      if (params.getInstalments().isEmpty()) {
        throw new InvalidRequestException("instalments must be a non-empty list", "instalments");
      }
      for (int i = 0; i < params.getInstalments().size(); i++) {
        CreateControlNumberParams.Instalment in = params.getInstalments().get(i);
        Validate.amount(in.amount(), 1, MAX_AMOUNT, "instalments[" + i + "].amount");
        Validate.required(in.dueAt(), "instalments[" + i + "].due_at");
        Validate.dateString(in.dueAt(), "instalments[" + i + "].due_at");
      }
    }
    ApiResponse r = client.send("POST", Resources.path("control-numbers"), null, params, options);
    return Resources.decode(r, ControlNumber.class);
  }

  public ControlNumber create(CreateControlNumberParams params) {
    return create(params, null);
  }

  public Page<ControlNumber> list(ListControlNumbersParams params, RequestOptions options) {
    ListControlNumbersParams p = params == null ? new ListControlNumbersParams() : params;
    Validate.enumValue(p.getStatus(), "status", STATUSES);
    Validate.enumValue(p.getState(), "state", STATES);
    Validate.string(p.getQ(), "q", 0, 80);
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "status", p.getStatus());
    Resources.put(q, "state", p.getState());
    Resources.put(q, "batch", p.getBatch());
    Resources.put(q, "customer", p.getCustomer());
    Resources.put(q, "q", p.getQ());
    ApiResponse r = client.send("GET", Resources.path("control-numbers"), q, null, options);
    return Page.fromResponse(
        r,
        ControlNumber.class,
        cursor -> {
          ListControlNumbersParams next =
              new ListControlNumbersParams()
                  .status(p.getStatus())
                  .state(p.getState())
                  .batch(p.getBatch())
                  .customer(p.getCustomer())
                  .q(p.getQ())
                  .cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<ControlNumber> list(ListControlNumbersParams params) {
    return list(params, null);
  }

  /** The number with every payment entry recorded against it. */
  public ControlNumber get(String id, RequestOptions options) {
    ApiResponse r =
        client.send(
            "GET", Resources.path("control-numbers", Validate.id(id, "id")), null, null, options);
    return Resources.decode(r, ControlNumber.class);
  }

  public ControlNumber get(String id) {
    return get(id, null);
  }

  /**
   * Only active numbers can be cancelled; the reason (3 to 500 characters) is kept on the number.
   */
  public ControlNumber cancel(String id, String reason, RequestOptions options) {
    Validate.required(reason, "reason");
    Validate.string(reason, "reason", 3, 500);
    ApiResponse r =
        client.send(
            "POST",
            Resources.path("control-numbers", Validate.id(id, "id"), "cancel"),
            null,
            Map.of("reason", reason),
            options);
    return Resources.decode(r, ControlNumber.class);
  }

  public ControlNumber cancel(String id, String reason) {
    return cancel(id, reason, null);
  }
}
