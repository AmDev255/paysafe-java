package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tz.co.paysafe.errors.PollingTimeoutException;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.ListCustomersParams;
import tz.co.paysafe.params.ListPaymentsParams;

class PagePollingTest {
  private static ObjectNode with(JsonNode base, String field, String value) {
    ObjectNode n = base.deepCopy();
    n.put(field, value);
    return n;
  }

  private static JsonNode payment() {
    return (JsonNode) Support.successOf(Support.fixture("getPayment"))[1];
  }

  private static String list(JsonNode... items) {
    ObjectNode n = Json.mapper().createObjectNode();
    n.put("object", "list");
    var arr = n.putArray("data");
    for (JsonNode i : items) {
      arr.add(i);
    }
    return n.toString();
  }

  @Test
  void autoPagingKeepsFilters() {
    Support.Harness h = Support.client();
    ObjectNode first =
        Json.mapper()
            .createObjectNode()
            .put("object", "list")
            .put("has_more", true)
            .put("next_cursor", "c2");
    first.putArray("data").add(with(payment(), "id", "pay_1")).add(with(payment(), "id", "pay_2"));
    ObjectNode second =
        Json.mapper()
            .createObjectNode()
            .put("object", "list")
            .put("has_more", false)
            .putNull("next_cursor");
    second.putArray("data").add(with(payment(), "id", "pay_3"));
    h.http().json(200, first, null).json(200, second, null);
    Page<Payment> page =
        h.client().payments().list(new ListPaymentsParams().status("succeeded").limit(2));
    assertEquals(2, page.size());
    assertTrue(page.hasMore());
    List<String> ids = new ArrayList<>();
    for (Payment p : page.autoPagingIterable()) {
      ids.add(p.id());
    }
    assertEquals(List.of("pay_1", "pay_2", "pay_3"), ids);
    assertEquals(2, h.http().requests.size());
    assertEquals(
        "limit=2&cursor=c2&status=succeeded", h.http().requests.get(1).uri().getRawQuery());
    assertEquals(list(), list());
  }

  @Test
  void lastPageHasNoNext() {
    Support.Harness h = Support.client();
    h.http()
        .json(
            200, "{\"object\":\"list\",\"data\":[],\"has_more\":false,\"next_cursor\":null}", null);
    Page<?> page = h.client().customers().list(new ListCustomersParams());
    assertNull(page.nextPage());
    assertEquals(0, page.size());
  }

  @Test
  void waitForTerminalReportsUpdates() {
    Support.Harness h = Support.client();
    for (String s : List.of("pending", "processing", "processing", "succeeded")) {
      h.http().json(200, with(payment(), "status", s), null);
    }
    List<String> seen = new ArrayList<>();
    Payment p =
        h.client()
            .payments()
            .waitForTerminal(
                "pay_01J7A9Q0K3M4N5P6R7S8T9V0W1", WaitOptions.defaults().onUpdate(seen::add));
    assertEquals("succeeded", p.status());
    assertTrue(p.isSuccessful());
    assertEquals(List.of("pending", "processing", "succeeded"), seen);
    assertEquals(
        List.of(Duration.ofSeconds(2), Duration.ofSeconds(2), Duration.ofSeconds(2)),
        h.sleeps().durations);
  }

  @Test
  void waitTimesOutWithLastObject() {
    Support.Harness h = Support.client();
    for (int i = 0; i < 4; i++) {
      h.http().json(200, with(payment(), "status", "processing"), null);
    }
    PollingTimeoutException e =
        assertThrows(
            PollingTimeoutException.class,
            () ->
                h.client()
                    .payments()
                    .waitForTerminal(
                        "pay_01J7A9Q0K3M4N5P6R7S8T9V0W1",
                        WaitOptions.defaults()
                            .interval(Duration.ofSeconds(2))
                            .timeout(Duration.ofSeconds(6))));
    assertEquals("processing", ((Payment) e.getLastSeen()).status());
    assertEquals(4, h.http().requests.size());
  }

  @Test
  void waitCanBeCancelled() {
    Support.Harness h = Support.client();
    h.http()
        .json(
            200,
            with(
                (JsonNode) Support.successOf(Support.fixture("getRefund"))[1], "status", "pending"),
            null);
    assertThrows(
        PollingTimeoutException.class,
        () ->
            h.client()
                .refunds()
                .waitForTerminal(
                    "rfd_01J7A9Q0K3M4N5P6R7S8T9V0W1",
                    WaitOptions.defaults().shouldStop(() -> true)));
  }

  @Test
  void waitSlowsDownAfterThirtySeconds() {
    Support.Harness h = Support.client();
    JsonNode transfer = (JsonNode) Support.successOf(Support.fixture("getTransfer"))[1];
    for (int i = 0; i < 20; i++) {
      h.http().json(200, with(transfer, "status", "in_review"), null);
    }
    h.http().json(200, with(transfer, "status", "completed"), null);
    h.client().transfers().waitForTerminal("trf_01J7A9Q0K3M4N5P6R7S8T9V0W1");
    assertEquals(Duration.ofSeconds(2), h.sleeps().durations.get(0));
    assertEquals(Duration.ofSeconds(5), h.sleeps().durations.get(h.sleeps().durations.size() - 1));
  }
}
