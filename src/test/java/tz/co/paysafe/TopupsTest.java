package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tz.co.paysafe.errors.InvalidRequestException;
import tz.co.paysafe.models.Topup;
import tz.co.paysafe.params.CreateTopupParams;
import tz.co.paysafe.params.ListParams;

class TopupsTest {
  private static final String ID = "pay_01KD7Q2M8XN4T6R9V3B5C7E1FH";

  private static ObjectNode topup(String id) {
    ObjectNode n = Json.mapper().createObjectNode();
    n.put("id", id).put("object", "topup").put("status", "created").put("amount", 500000);
    n.put("currency", "TZS").putNull("fee");
    n.putNull("net");
    n.put("phone", "+255712345000").put("prompt", false).putNull("checkout");
    n.put("reference", "FLOAT-DEC-03").put("description", "Balance top-up").putNull("failure");
    n.put("livemode", false).put("expires_at", "2026-12-03T10:30:00.000Z").putNull("succeeded_at");
    n.put("created_at", "2026-12-03T10:00:00.000Z").put("updated_at", "2026-12-03T10:00:00.000Z");
    return n;
  }

  private static ObjectNode list(boolean hasMore, String cursor, ObjectNode... items) {
    ObjectNode n = Json.mapper().createObjectNode().put("object", "list").put("has_more", hasMore);
    if (cursor == null) {
      n.putNull("next_cursor");
    } else {
      n.put("next_cursor", cursor);
    }
    var arr = n.putArray("data");
    for (ObjectNode i : items) {
      arr.add(i);
    }
    return n;
  }

  @Test
  void createSendsDocumentedRequest() throws IOException {
    Support.Harness h = Support.client();
    h.http().json(202, topup(ID), null);
    Topup t =
        h.client()
            .topups()
            .create(
                CreateTopupParams.of(500000, "+255712345000")
                    .prompt(false)
                    .reference("FLOAT-DEC-03"),
                RequestOptions.idempotencyKey("topup-1"));
    var req = h.http().requests.get(0);
    assertEquals("POST", req.method());
    assertEquals("/v1/topups", req.uri().getPath());
    assertEquals("topup-1", h.http().lastHeader("Idempotency-Key"));
    JsonNode sent = Json.mapper().readTree(h.http().lastBody());
    assertEquals(4, sent.size());
    assertEquals(500000, sent.get("amount").asLong());
    assertEquals("+255712345000", sent.get("phone").asText());
    assertFalse(sent.get("prompt").asBoolean());
    assertEquals("FLOAT-DEC-03", sent.get("reference").asText());
    assertEquals(ID, t.id());
    assertEquals("topup", t.object());
    assertNull(t.checkout());
    assertNull(t.fee());
    assertFalse(t.prompt());
    assertNotNull(t.lastResponse());
  }

  @Test
  void createGeneratesKeyAndOmitsPrompt() throws IOException {
    Support.Harness h = Support.client();
    h.http().json(202, topup(ID), null);
    h.client().topups().create(CreateTopupParams.of(5000, "+255712345000"));
    assertNotNull(h.http().lastHeader("Idempotency-Key"));
    assertFalse(Json.mapper().readTree(h.http().lastBody()).has("prompt"));
  }

  @Test
  void createValidatesBeforeSending() {
    List<CreateTopupParams> bad =
        List.of(
            CreateTopupParams.of(999, "+255712345000"),
            CreateTopupParams.of(10_000_001, "+255712345000"),
            CreateTopupParams.of(5000, "0712345000"),
            CreateTopupParams.of(5000, "+255712345000").currency("USD"),
            CreateTopupParams.of(5000, "+255712345000").reference("x".repeat(121)),
            CreateTopupParams.of(5000, "+255712345000").description("x".repeat(256)),
            CreateTopupParams.of(5000, "+255712345000").expiresIn(59),
            CreateTopupParams.of(5000, "+255712345000").expiresIn(86401),
            new CreateTopupParams().amount(5000));
    for (CreateTopupParams p : bad) {
      Support.Harness h = Support.client();
      assertThrows(InvalidRequestException.class, () -> h.client().topups().create(p));
      assertEquals(0, h.http().requests.size());
    }
  }

  @Test
  void getExposesCheckout() {
    Support.Harness h = Support.client();
    ObjectNode body = topup(ID);
    body.put("status", "requires_action");
    body.putObject("checkout")
        .put("pay_token", "80008000")
        .put("qr", "000201010212")
        .putNull("url");
    h.http().json(200, body, null);
    Topup t = h.client().topups().get(ID);
    var req = h.http().requests.get(0);
    assertEquals("GET", req.method());
    assertEquals("/v1/topups/" + ID, req.uri().getPath());
    assertNull(h.http().lastHeader("Idempotency-Key"));
    assertEquals("80008000", t.checkout().payToken());
    assertNull(t.checkout().url());
    assertFalse(t.isTerminal());
  }

  @Test
  void getRejectsBadId() {
    Support.Harness h = Support.client();
    assertThrows(InvalidRequestException.class, () -> h.client().topups().get("../payments"));
    assertEquals(0, h.http().requests.size());
  }

  @Test
  void listAutoPagesWithSameLimit() {
    Support.Harness h = Support.client();
    h.http()
        .json(200, list(true, "c2", topup("pay_1")), null)
        .json(200, list(false, null, topup("pay_2")), null);
    Page<Topup> page = h.client().topups().list(new ListParams.Simple().limit(1));
    assertTrue(page.hasMore());
    List<String> ids = new ArrayList<>();
    for (Topup t : page.autoPagingIterable()) {
      ids.add(t.id());
    }
    assertEquals(List.of("pay_1", "pay_2"), ids);
    assertEquals("/v1/topups", h.http().requests.get(0).uri().getPath());
    assertEquals("limit=1&cursor=c2", h.http().requests.get(1).uri().getRawQuery());
  }
}
