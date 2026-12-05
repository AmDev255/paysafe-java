package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tz.co.paysafe.errors.ConfigurationException;
import tz.co.paysafe.models.BalanceObject;

class ClientTest {
  private static JsonNode balance() {
    return (JsonNode) Support.successOf(Support.fixture("getBalance"))[1];
  }

  @Test
  void environmentFromKeyPrefix() {
    Support.FakeTransport t = new Support.FakeTransport();
    assertEquals(
        Environment.TEST,
        PaySafe.builder().apiKey(Support.TEST_KEY).transport(t).build().environment());
    assertEquals(
        Environment.LIVE,
        PaySafe.builder()
            .apiKey("paysafe_live_9f2Kx7Qm3Rt8Vw2Yz5Ab1Cd4Ef6Gh9Jk")
            .transport(t)
            .build()
            .environment());
    assertThrows(
        ConfigurationException.class,
        () -> PaySafe.builder().apiKey("sk_test_abc").transport(t).build());
  }

  @Test
  void missingKeyIsRejected() {
    if (System.getenv("PAYSAFE_SECRET_KEY") == null) {
      assertThrows(
          ConfigurationException.class,
          () -> PaySafe.builder().transport(new Support.FakeTransport()).build());
    }
  }

  @Test
  void standardHeaders() {
    Support.Harness h = Support.client();
    h.http().json(200, balance(), null);
    h.client().balance().get();
    assertEquals("Bearer " + Support.TEST_KEY, h.http().lastHeader("Authorization"));
    assertEquals("application/json", h.http().lastHeader("Accept"));
    assertTrue(h.http().lastHeader("User-Agent").startsWith("paysafe-java/" + PaySafe.VERSION));
    assertEquals(null, h.http().lastHeader("Content-Type"));
    assertEquals("https://api.test.invalid/v1/balance", h.http().last().uri().toString());
  }

  @Test
  void apiVersionHeader() {
    Support.FakeTransport t = new Support.FakeTransport().json(200, balance(), null);
    PaySafe c =
        PaySafe.builder().apiKey(Support.TEST_KEY).apiVersion("2026-09-07").transport(t).build();
    c.balance().get();
    assertEquals("2026-09-07", t.lastHeader("PaySafe-Version"));
  }

  @Test
  void responseMetadataOnModels() {
    Support.Harness h = Support.client();
    h.http()
        .json(
            200,
            balance(),
            Map.of(
                "X-RateLimit-Limit",
                "50",
                "X-RateLimit-Remaining",
                "49",
                "X-RateLimit-Reset",
                "1788775205"));
    BalanceObject b = h.client().balance().get();
    assertNotNull(b.lastResponse());
    assertEquals(200, b.lastResponse().status());
    assertEquals(Support.REQUEST_ID, b.lastResponse().requestId());
    assertEquals(49L, b.lastResponse().rateLimit().remaining());
    assertFalse(b.lastResponse().idempotentReplayed());
    assertFalse(new String(Json.encodeBytes(b)).contains("lastResponse"));
  }

  @Test
  void lowLevelRequest() {
    Support.Harness h = Support.client();
    h.http().json(200, balance(), null);
    ApiResponse r = h.client().request("get", "v1/balance", null, null, null);
    assertEquals(200, r.status());
  }

  @Test
  void loggerRecordsWithoutSecrets() {
    List<LogRecord> records = new ArrayList<>();
    Support.FakeTransport t = new Support.FakeTransport().json(200, balance(), null);
    PaySafe c =
        PaySafe.builder().apiKey(Support.TEST_KEY).transport(t).logger(records::add).build();
    c.balance().get();
    assertEquals(1, records.size());
    assertEquals("GET", records.get(0).method());
    assertEquals("/v1/balance", records.get(0).path());
    assertEquals(200, records.get(0).status());
    assertFalse(records.toString().contains(Support.TEST_KEY));
  }
}
