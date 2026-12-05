package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.ConnectException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tz.co.paysafe.errors.ApiConnectionException;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.ApiTimeoutException;
import tz.co.paysafe.errors.IdempotencyConflictException;
import tz.co.paysafe.errors.InternalException;
import tz.co.paysafe.errors.PaySafeException;
import tz.co.paysafe.errors.ProviderException;
import tz.co.paysafe.errors.ValidationException;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.CreatePaymentParams;
import tz.co.paysafe.params.CreateRefundParams;
import tz.co.paysafe.params.ListPaymentsParams;
import tz.co.paysafe.params.WebhookEndpointParams;

class RetryTest {
  private static final Map<String, Class<? extends PaySafeException>> ERRORS =
      Map.of(
          "ApiError", ApiException.class,
          "ApiConnectionError", ApiConnectionException.class,
          "IdempotencyConflictError", IdempotencyConflictException.class,
          "ValidationError", ValidationException.class,
          "InternalError", InternalException.class,
          "ProviderError", ProviderException.class);

  static Stream<JsonNode> scenarios() {
    List<JsonNode> out = new ArrayList<>();
    Support.fixture("retry-scenarios").get("scenarios").forEach(out::add);
    return out.stream();
  }

  private static Object call(PaySafe c, String id, JsonNode f) throws IOException {
    switch (id) {
      case "getBalance":
        return c.balance().get();
      case "getPayment":
        return c.payments().get("pay_01J7A9Q0K3M4N5P6R7S8T9V0W1");
      case "listPayments":
        return c.payments().list(new ListPaymentsParams());
      case "createPayment":
        return c.payments()
            .create(Json.decode(Support.bytes(f.get("minimalBody")), CreatePaymentParams.class));
      case "createRefund":
        return c.refunds()
            .create(Json.decode(Support.bytes(f.get("minimalBody")), CreateRefundParams.class));
      case "createWebhookEndpoint":
        return c.webhookEndpoints()
            .create(Json.decode(Support.bytes(f.get("minimalBody")), WebhookEndpointParams.class));
      default:
        throw new IllegalArgumentException(id);
    }
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("scenarios")
  void scenario(JsonNode sc) throws IOException {
    JsonNode f = Support.fixture(sc.get("request").asText());
    Object[] success = Support.successOf(f);
    Support.Harness h = Support.client();
    for (JsonNode step : sc.get("sequence")) {
      if (step.path("networkError").asBoolean(false)) {
        h.http().error(new ConnectException("Connection refused"));
      } else if (step.path("timeout").asBoolean(false)) {
        h.http().timeout();
      } else if (step.has("rawBody")) {
        h.http()
            .raw(
                step.get("status").asInt(),
                step.get("rawBody").asText().getBytes(StandardCharsets.UTF_8),
                Map.of("Content-Type", "text/html"),
                false);
      } else if (step.get("status").asInt() < 300) {
        Map<String, String> headers = Support.headerMap((JsonNode) success[2]);
        headers.putAll(Support.headerMap(step.get("headers")));
        h.http().json((Integer) success[0], (JsonNode) success[1], headers);
      } else {
        String code = step.hasNonNull("code") ? step.get("code").asText() : "internal_error";
        h.http()
            .json(
                step.get("status").asInt(),
                "{\"error\":{\"code\":\""
                    + code
                    + "\",\"message\":\""
                    + code
                    + "\",\"request_id\":\"req_x\"}}",
                Support.headerMap(step.get("headers")));
      }
    }
    JsonNode expect = sc.get("expect");
    Object result = null;
    PaySafeException raised = null;
    try {
      result = call(h.client(), sc.get("request").asText(), f);
    } catch (PaySafeException e) {
      raised = e;
    }
    if (expect.has("error")) {
      assertNotNull(raised, "expected " + expect.get("error").asText());
      assertInstanceOf(ERRORS.get(expect.get("error").asText()), raised, raised.toString());
      if (expect.has("code")) {
        assertEquals(expect.get("code").asText(), ((ApiException) raised).getCode());
      }
    } else {
      assertNull(raised, String.valueOf(raised));
    }
    assertEquals(expect.get("attempts").asInt(), h.http().requests.size(), "attempt count");
    assertEquals(0, h.http().pending(), "every queued response consumed");
    if (expect.path("sameIdempotencyKey").asBoolean(false)) {
      Set<String> keys = new HashSet<>();
      h.http()
          .requests
          .forEach(r -> keys.add(r.headers().firstValue("Idempotency-Key").orElse("")));
      assertEquals(1, keys.size());
      assertTrue(!keys.contains(""));
    }
    if (expect.has("sleptAtLeastMs")) {
      assertTrue(h.sleeps().total().toMillis() >= expect.get("sleptAtLeastMs").asLong());
    }
    if (expect.has("idempotentReplayed")) {
      assertEquals(
          expect.get("idempotentReplayed").asBoolean(),
          ((Payment) result).lastResponse().idempotentReplayed());
    }
  }

  @Test
  void timeoutIsDistinguished() {
    Support.Harness h = Support.client(0);
    h.http().timeout();
    assertThrows(ApiTimeoutException.class, () -> h.client().balance().get());
  }

  @Test
  void perRequestMaxRetriesAndGeneratedKeyReuse() {
    Support.Harness h = Support.client();
    h.http()
        .json(
            503,
            "{\"error\":{\"code\":\"service_unavailable\",\"message\":\"x\",\"request_id\":\"r\"}}",
            null);
    assertThrows(
        ApiException.class,
        () ->
            h.client()
                .payments()
                .create(
                    CreatePaymentParams.of(10000, "+255712340000"),
                    RequestOptions.builder().idempotencyKey("k-1").maxRetries(0).build()));
    assertEquals(1, h.http().requests.size());

    Object[] success = Support.successOf(Support.fixture("createPayment"));
    h.http()
        .json(
            500,
            "{\"error\":{\"code\":\"internal_error\",\"message\":\"x\",\"request_id\":\"r\"}}",
            null);
    h.http()
        .json(
            (Integer) success[0], (JsonNode) success[1], Support.headerMap((JsonNode) success[2]));
    Payment p = h.client().payments().create(CreatePaymentParams.of(10000, "+255712340000"));
    String key = p.lastResponse().idempotencyKey();
    assertEquals(36, key.length());
    assertEquals(
        key, h.http().requests.get(1).headers().firstValue("Idempotency-Key").orElse(null));
    assertEquals(
        key, h.http().requests.get(2).headers().firstValue("Idempotency-Key").orElse(null));
    assertEquals(Duration.ZERO.compareTo(h.sleeps().total()) <= 0, true);
  }
}
