package tz.co.paysafe.resources;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Json;
import tz.co.paysafe.Models;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.InvalidRequestException;
import tz.co.paysafe.models.Event;
import tz.co.paysafe.models.WebhookEndpoint;
import tz.co.paysafe.params.WebhookEndpointParams;

public final class WebhookEndpoints {
  private final PaySafe client;

  public WebhookEndpoints(PaySafe client) {
    this.client = client;
  }

  private static void validateEvents(List<String> events) {
    if (events == null) {
      return;
    }
    if (events.isEmpty()) {
      throw new InvalidRequestException(
          "events must be a non-empty list of event types or [\"*\"]", "events");
    }
    for (String e : events) {
      if (!"*".equals(e) && !Event.TYPES.contains(e)) {
        throw new InvalidRequestException("Unknown event type " + e, "events");
      }
    }
  }

  /** Every endpoint of the project; the API does not paginate this resource. */
  public List<WebhookEndpoint> list(RequestOptions options) {
    ApiResponse r = client.send("GET", Resources.path("webhook-endpoints"), null, null, options);
    JsonNode root = Json.tree(r.body());
    List<WebhookEndpoint> out = new ArrayList<>();
    if (root != null && root.path("data").isArray()) {
      for (JsonNode item : root.get("data")) {
        try {
          out.add(Models.withResponse(Json.mapper().treeToValue(item, WebhookEndpoint.class), r));
        } catch (IOException e) {
          throw new ApiException(
              r.status(),
              "invalid_json",
              "The API returned a body this SDK could not parse",
              r.requestId(),
              null,
              null,
              null,
              r.headers(),
              null,
              r.rateLimit());
        }
      }
    }
    return out;
  }

  public List<WebhookEndpoint> list() {
    return list(null);
  }

  /** Registers an endpoint. The signing secret is only returned here; store it immediately. */
  public WebhookEndpoint create(WebhookEndpointParams params, RequestOptions options) {
    Validate.required(params.getUrl(), "url");
    Validate.url(params.getUrl(), "url", 500);
    if (params.getDescription() != null) {
      Validate.string(params.getDescription().orElse(null), "description", 0, 255);
    }
    validateEvents(params.getEvents());
    return Resources.decode(
        client.send("POST", Resources.path("webhook-endpoints"), null, params, options),
        WebhookEndpoint.class);
  }

  public WebhookEndpoint create(WebhookEndpointParams params) {
    return create(params, null);
  }

  public WebhookEndpoint get(String id, RequestOptions options) {
    return Resources.decode(
        client.send(
            "GET", Resources.path("webhook-endpoints", Validate.id(id, "id")), null, null, options),
        WebhookEndpoint.class);
  }

  public WebhookEndpoint get(String id) {
    return get(id, null);
  }

  public WebhookEndpoint update(String id, WebhookEndpointParams params, RequestOptions options) {
    Validate.url(params.getUrl(), "url", 500);
    if (params.getDescription() != null) {
      Validate.string(params.getDescription().orElse(null), "description", 0, 255);
    }
    Validate.enumValue(params.getStatus(), "status", List.of("ENABLED", "DISABLED"));
    validateEvents(params.getEvents());
    return Resources.decode(
        client.send(
            "PATCH",
            Resources.path("webhook-endpoints", Validate.id(id, "id")),
            null,
            params,
            options),
        WebhookEndpoint.class);
  }

  public WebhookEndpoint update(String id, WebhookEndpointParams params) {
    return update(id, params, null);
  }

  public void delete(String id, RequestOptions options) {
    client.send(
        "DELETE", Resources.path("webhook-endpoints", Validate.id(id, "id")), null, null, options);
  }

  public void delete(String id) {
    delete(id, null);
  }
}
