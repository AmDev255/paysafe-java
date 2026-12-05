package tz.co.paysafe.resources;

import java.util.List;
import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.models.PaymentLink;
import tz.co.paysafe.params.CreatePaymentLinkParams;
import tz.co.paysafe.params.ListPaymentLinksParams;
import tz.co.paysafe.params.UpdatePaymentLinkParams;

public final class PaymentLinks {
  public static final List<String> STATUSES = List.of("active", "paused", "archived");

  private final PaySafe client;

  public PaymentLinks(PaySafe client) {
    this.client = client;
  }

  public PaymentLink create(CreatePaymentLinkParams params, RequestOptions options) {
    Validate.required(params.getTitle(), "title");
    Validate.string(params.getTitle(), "title", 2, 120);
    Validate.string(params.getDescription(), "description", 1, 1000);
    Validate.optionalAmount(params.getAmount(), Payments.MIN_AMOUNT, Payments.MAX_AMOUNT, "amount");
    Validate.optionalAmount(
        params.getMinAmount(), Payments.MIN_AMOUNT, Payments.MAX_AMOUNT, "min_amount");
    Validate.optionalAmount(
        params.getMaxAmount(), Payments.MIN_AMOUNT, Payments.MAX_AMOUNT, "max_amount");
    Validate.enumValue(params.getCurrency(), "currency", List.of("TZS"));
    Validate.optionalAmount(params.getMaxPayments(), 1, 1_000_000, "max_payments");
    Validate.dateString(params.getExpiresAt(), "expires_at");
    Validate.string(params.getSuccessMessage(), "success_message", 1, 255);
    Validate.url(params.getRedirectUrl(), "redirect_url", 500);
    Validate.string(params.getLogo(), "logo", 0, 240);
    Validate.string(params.getAccentColor(), "accent_color", 0, 32);
    ApiResponse r = client.send("POST", Resources.path("payment-links"), null, params, options);
    return Resources.decode(r, PaymentLink.class);
  }

  public PaymentLink create(CreatePaymentLinkParams params) {
    return create(params, null);
  }

  public Page<PaymentLink> list(ListPaymentLinksParams params, RequestOptions options) {
    ListPaymentLinksParams p = params == null ? new ListPaymentLinksParams() : params;
    Validate.enumValue(p.getStatus(), "status", STATUSES);
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "status", p.getStatus());
    ApiResponse r = client.send("GET", Resources.path("payment-links"), q, null, options);
    return Page.fromResponse(
        r,
        PaymentLink.class,
        cursor -> {
          ListPaymentLinksParams next =
              new ListPaymentLinksParams().status(p.getStatus()).cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<PaymentLink> list(ListPaymentLinksParams params) {
    return list(params, null);
  }

  public PaymentLink get(String id, RequestOptions options) {
    ApiResponse r =
        client.send(
            "GET", Resources.path("payment-links", Validate.id(id, "id")), null, null, options);
    return Resources.decode(r, PaymentLink.class);
  }

  public PaymentLink get(String id) {
    return get(id, null);
  }

  /**
   * Pause, resume, archive or edit a link. The amount cannot be changed; archiving is permanent.
   */
  public PaymentLink update(String id, UpdatePaymentLinkParams params, RequestOptions options) {
    Validate.string(params.getTitle(), "title", 2, 120);
    Validate.enumValue(params.getStatus(), "status", STATUSES);
    if (params.getDescription() != null) {
      Validate.string(params.getDescription().orElse(null), "description", 1, 1000);
    }
    if (params.getMaxPayments() != null) {
      Validate.optionalAmount(params.getMaxPayments().orElse(null), 1, 1_000_000, "max_payments");
    }
    if (params.getExpiresAt() != null) {
      Validate.dateString(params.getExpiresAt().orElse(null), "expires_at");
    }
    if (params.getSuccessMessage() != null) {
      Validate.string(params.getSuccessMessage().orElse(null), "success_message", 1, 255);
    }
    if (params.getRedirectUrl() != null) {
      Validate.url(params.getRedirectUrl().orElse(null), "redirect_url", 500);
    }
    if (params.getLogo() != null) {
      Validate.string(params.getLogo().orElse(null), "logo", 0, 240);
    }
    if (params.getAccentColor() != null) {
      Validate.string(params.getAccentColor().orElse(null), "accent_color", 0, 32);
    }
    ApiResponse r =
        client.send(
            "PATCH", Resources.path("payment-links", Validate.id(id, "id")), null, params, options);
    return Resources.decode(r, PaymentLink.class);
  }

  public PaymentLink update(String id, UpdatePaymentLinkParams params) {
    return update(id, params, null);
  }

  public PaymentLink pause(String id) {
    return update(id, new UpdatePaymentLinkParams().status("paused"));
  }

  public PaymentLink resume(String id) {
    return update(id, new UpdatePaymentLinkParams().status("active"));
  }

  public PaymentLink archive(String id) {
    return update(id, new UpdatePaymentLinkParams().status("archived"));
  }
}
