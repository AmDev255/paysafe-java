package tz.co.paysafe.resources;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Json;
import tz.co.paysafe.Models;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.params.ListParams;

/** Helpers shared by the resource classes. */
final class Resources {
  private Resources() {}

  static String path(String... segments) {
    StringBuilder p = new StringBuilder("/v1");
    for (String s : segments) {
      p.append('/').append(URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20"));
    }
    return p.toString();
  }

  static <T> T decode(ApiResponse response, Class<T> type) {
    if (response.body().length == 0) {
      return null;
    }
    try {
      return Models.withResponse(Json.decode(response.body(), type), response);
    } catch (IOException e) {
      throw new ApiException(
          response.status(),
          "invalid_json",
          "The API returned a body this SDK could not parse: " + e.getMessage(),
          response.requestId(),
          null,
          null,
          null,
          response.headers(),
          null,
          response.rateLimit());
    }
  }

  static Map<String, String> query(ListParams<?> params) {
    Map<String, String> q = new LinkedHashMap<>();
    if (params == null) {
      return q;
    }
    Validate.limit(params.getLimit());
    Validate.cursor(params.getCursor());
    if (params.getLimit() != null) {
      q.put("limit", String.valueOf(params.getLimit()));
    }
    put(q, "cursor", params.getCursor());
    return q;
  }

  static void put(Map<String, String> q, String key, String value) {
    if (value != null && !value.isEmpty()) {
      q.put(key, value);
    }
  }

  static void put(Map<String, String> q, String key, Instant value) {
    if (value != null) {
      q.put(key, value.toString());
    }
  }

  static RequestOptions withKey(RequestOptions options) {
    RequestOptions o = options == null ? RequestOptions.builder().build() : options;
    if (o.getIdempotencyKey() != null) {
      return o;
    }
    return o.toBuilder().idempotencyKey(UUID.randomUUID().toString()).build();
  }
}
