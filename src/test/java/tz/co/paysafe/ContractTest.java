package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.models.WebhookEndpoint;
import tz.co.paysafe.params.CreateControlNumberParams;
import tz.co.paysafe.params.CreatePaymentLinkParams;
import tz.co.paysafe.params.CreatePaymentParams;
import tz.co.paysafe.params.CreateRefundParams;
import tz.co.paysafe.params.CreateTransferParams;
import tz.co.paysafe.params.ListControlNumbersParams;
import tz.co.paysafe.params.ListCustomersParams;
import tz.co.paysafe.params.ListEventsParams;
import tz.co.paysafe.params.ListParams;
import tz.co.paysafe.params.ListPaymentLinksParams;
import tz.co.paysafe.params.ListPaymentsParams;
import tz.co.paysafe.params.ListRefundsParams;
import tz.co.paysafe.params.UpdatePaymentLinkParams;
import tz.co.paysafe.params.WebhookEndpointParams;

/**
 * Drives every operation from the shared fixtures. Request bodies are built by decoding the fixture
 * body into the params class.
 */
class ContractTest {
  private static final String ID = "pay_01J7A9Q0K3M4N5P6R7S8T9V0W1";
  private static final String KEY = "order-8812-attempt-1";
  private static final RequestOptions KEYED = RequestOptions.idempotencyKey(KEY);

  private static <T> T params(JsonNode body, Class<T> type) {
    try {
      return Json.decode(Support.bytes(body), type);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String s(JsonNode q, String k) {
    return q.hasNonNull(k) ? q.get(k).asText() : null;
  }

  private static Instant t(JsonNode q, String k) {
    return q.hasNonNull(k) ? Instant.parse(q.get(k).asText()) : null;
  }

  private static <L extends ListParams<L>> L paged(L p, JsonNode q) {
    if (q.hasNonNull("limit")) {
      p.limit(q.get("limit").asInt());
    }
    return p.cursor(s(q, "cursor"));
  }

  static Map<String, BiFunction<PaySafe, JsonNode, Object>> calls() {
    Map<String, BiFunction<PaySafe, JsonNode, Object>> m = new HashMap<>();
    m.put(
        "createPayment",
        (c, f) -> c.payments().create(params(f.get("body"), CreatePaymentParams.class), KEYED));
    m.put(
        "listPayments",
        (c, f) ->
            c.payments()
                .list(
                    paged(new ListPaymentsParams(), f.get("query"))
                        .status(s(f.get("query"), "status"))
                        .reference(s(f.get("query"), "reference"))
                        .customerPhone(s(f.get("query"), "customer_phone"))
                        .createdGte(t(f.get("query"), "created_gte"))
                        .createdLte(t(f.get("query"), "created_lte"))));
    m.put("getPayment", (c, f) -> c.payments().get(ID));
    m.put("cancelPayment", (c, f) -> c.payments().cancel(ID, s(f.get("body"), "reason"), KEYED));
    m.put(
        "createPaymentLink",
        (c, f) -> c.paymentLinks().create(params(f.get("body"), CreatePaymentLinkParams.class)));
    m.put(
        "listPaymentLinks",
        (c, f) ->
            c.paymentLinks()
                .list(
                    paged(new ListPaymentLinksParams(), f.get("query"))
                        .status(s(f.get("query"), "status"))));
    m.put("getPaymentLink", (c, f) -> c.paymentLinks().get(ID));
    m.put(
        "updatePaymentLink",
        (c, f) ->
            c.paymentLinks().update(ID, params(f.get("body"), UpdatePaymentLinkParams.class)));
    m.put(
        "createControlNumber",
        (c, f) ->
            c.controlNumbers().create(params(f.get("body"), CreateControlNumberParams.class)));
    m.put(
        "listControlNumbers",
        (c, f) ->
            c.controlNumbers()
                .list(
                    paged(new ListControlNumbersParams(), f.get("query"))
                        .status(s(f.get("query"), "status"))
                        .state(s(f.get("query"), "state"))
                        .batch(s(f.get("query"), "batch"))
                        .customer(s(f.get("query"), "customer"))
                        .q(s(f.get("query"), "q"))));
    m.put("getControlNumber", (c, f) -> c.controlNumbers().get(ID));
    m.put(
        "cancelControlNumber", (c, f) -> c.controlNumbers().cancel(ID, s(f.get("body"), "reason")));
    m.put(
        "createRefund",
        (c, f) -> c.refunds().create(params(f.get("body"), CreateRefundParams.class), KEYED));
    m.put(
        "listRefunds",
        (c, f) ->
            c.refunds()
                .list(
                    paged(new ListRefundsParams(), f.get("query"))
                        .payment(s(f.get("query"), "payment"))
                        .status(s(f.get("query"), "status"))));
    m.put("getRefund", (c, f) -> c.refunds().get(ID));
    m.put("getBalance", (c, f) -> c.balance().get());
    m.put(
        "listTransactions",
        (c, f) -> c.balance().transactions(paged(new ListParams.Simple(), f.get("query"))));
    m.put(
        "listCustomers",
        (c, f) ->
            c.customers()
                .list(
                    paged(new ListCustomersParams(), f.get("query"))
                        .search(s(f.get("query"), "search"))));
    m.put("getCustomer", (c, f) -> c.customers().get(ID));
    m.put(
        "createTransfer",
        (c, f) -> c.transfers().create(params(f.get("body"), CreateTransferParams.class), KEYED));
    m.put(
        "listTransfers",
        (c, f) -> c.transfers().list(paged(new ListParams.Simple(), f.get("query"))));
    m.put("getTransfer", (c, f) -> c.transfers().get(ID));
    m.put("listWebhookEndpoints", (c, f) -> c.webhookEndpoints().list());
    m.put(
        "createWebhookEndpoint",
        (c, f) -> c.webhookEndpoints().create(params(f.get("body"), WebhookEndpointParams.class)));
    m.put("getWebhookEndpoint", (c, f) -> c.webhookEndpoints().get(ID));
    m.put(
        "updateWebhookEndpoint",
        (c, f) ->
            c.webhookEndpoints().update(ID, params(f.get("body"), WebhookEndpointParams.class)));
    m.put(
        "deleteWebhookEndpoint",
        (c, f) -> {
          c.webhookEndpoints().delete(ID);
          return null;
        });
    m.put(
        "listEvents",
        (c, f) ->
            c.events()
                .list(
                    paged(new ListEventsParams(), f.get("query"))
                        .type(s(f.get("query"), "type"))
                        .from(t(f.get("query"), "from"))
                        .to(t(f.get("query"), "to"))
                        .resourceId(s(f.get("query"), "resourceId"))));
    m.put("getEvent", (c, f) -> c.events().get(ID));
    return m;
  }

  static Stream<String> operations() {
    List<String> ids = new ArrayList<>();
    Support.fixture("index").get("operations").forEach(o -> ids.add(o.get("operationId").asText()));
    return ids.stream();
  }

  @Test
  void everyOperationHasACall() {
    assertEquals(new TreeSet<>(operations().toList()), new TreeSet<>(calls().keySet()));
  }

  private static Map<String, String> parseQuery(String raw) {
    Map<String, String> out = new HashMap<>();
    if (raw == null || raw.isEmpty()) {
      return out;
    }
    for (String pair : raw.split("&")) {
      int eq = pair.indexOf('=');
      out.put(
          URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
          URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
    }
    return out;
  }

  @ParameterizedTest
  @MethodSource("operations")
  void requestMatchesFixtureAndSuccessParses(String operationId) throws IOException {
    JsonNode f = Support.fixture(operationId);
    Object[] success = Support.successOf(f);
    Support.Harness h = Support.client();
    h.http()
        .json(
            (Integer) success[0], (JsonNode) success[1], Support.headerMap((JsonNode) success[2]));
    Object result = calls().get(operationId).apply(h.client(), f);
    var req = h.http().last();
    assertEquals(f.get("method").asText(), req.method());
    assertEquals(f.get("resolvedPath").asText(), req.uri().getPath());
    Map<String, String> want = new HashMap<>();
    f.get("query")
        .fields()
        .forEachRemaining(
            e -> {
              if (!e.getValue().isNull()) {
                want.put(e.getKey(), e.getValue().asText());
              }
            });
    assertEquals(want, parseQuery(req.uri().getRawQuery()));
    assertEquals("Bearer " + Support.TEST_KEY, h.http().lastHeader("Authorization"));
    if (f.get("headers").has("Idempotency-Key")) {
      assertEquals(KEY, h.http().lastHeader("Idempotency-Key"));
    } else {
      assertNull(h.http().lastHeader("Idempotency-Key"));
    }
    if (!f.get("body").isNull()) {
      assertEquals("application/json", h.http().lastHeader("Content-Type"));
      assertEquals(
          f.get("body"), Json.mapper().readTree(h.http().lastBody()), operationId + " body");
    } else {
      assertEquals(0, h.http().lastBody().length);
    }

    JsonNode body = (JsonNode) success[1];
    if (body == null || body.isNull()) {
      assertNull(result);
    } else if ("list".equals(body.path("object").asText())
        && !operationId.equals("listWebhookEndpoints")) {
      Page<?> page = (Page<?>) result;
      assertEquals(body.get("data").size(), page.size());
      assertEquals(body.get("has_more").asBoolean(), page.hasMore());
    } else if (operationId.equals("listWebhookEndpoints")) {
      @SuppressWarnings("unchecked")
      List<WebhookEndpoint> list = (List<WebhookEndpoint>) result;
      assertEquals(body.get("data").size(), list.size());
    } else {
      assertNotNull(result);
      JsonNode back = Json.mapper().readTree(Json.encodeBytes(result));
      body.fields()
          .forEachRemaining(
              e -> {
                if (!List.of("entries", "deliveries").contains(e.getKey())) {
                  JsonNode got = back.get(e.getKey());
                  if (!(e.getValue().isNull() && got == null)) {
                    assertEquals(e.getValue(), got, operationId + " field " + e.getKey());
                  }
                }
              });
      assertTrue(back.get("id") == null || back.get("id").asText().equals(body.get("id").asText()));
    }
  }

  @ParameterizedTest
  @MethodSource("operations")
  void everyDocumentedErrorRaisesTheMappedException(String operationId) {
    JsonNode f = Support.fixture(operationId);
    f.get("responses")
        .fields()
        .forEachRemaining(
            e -> {
              if (e.getKey().startsWith("2")) {
                return;
              }
              int status = Integer.parseInt(e.getKey().split("_")[0]);
              Support.Harness h = Support.client(0);
              h.http()
                  .json(
                      status,
                      e.getValue().get("body"),
                      Support.headerMap(e.getValue().get("headers")));
              ApiException ex =
                  assertThrows(
                      ApiException.class,
                      () -> calls().get(operationId).apply(h.client(), f),
                      operationId + " " + e.getKey());
              assertEquals(status, ex.getStatus());
              assertEquals(e.getValue().get("code").asText(), ex.getCode());
              assertEquals(
                  e.getValue().get("body").get("error").get("request_id").asText(),
                  ex.getRequestId());
              if (e.getValue().get("headers").has("Retry-After")) {
                assertEquals(
                    e.getValue().get("headers").get("Retry-After").asInt(), ex.getRetryAfter());
              }
            });
  }
}
