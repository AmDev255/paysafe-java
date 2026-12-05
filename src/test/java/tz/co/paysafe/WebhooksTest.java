package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import tz.co.paysafe.errors.SignatureVerificationException;
import tz.co.paysafe.models.Event;

class WebhooksTest {
  private final JsonNode v = Support.fixture("webhook-vector");
  private final String secret = v.get("secret").asText();
  private final byte[] body = v.get("body").asText().getBytes(StandardCharsets.UTF_8);
  private final byte[] tampered = v.get("tamperedBody").asText().getBytes(StandardCharsets.UTF_8);
  private final String header = v.get("header").asText();
  private final long now = v.get("nowValid").asLong();
  private final long ts = v.get("timestamp").asLong();

  private boolean verify(String s, byte[] b, String h, long at) {
    return Webhooks.verifySignature(List.of(s), b, h, 300, at);
  }

  @Test
  void documentedVectorVerifies() {
    assertTrue(verify(secret, body, header, now));
    String legacy = "t=" + ts + ",v1=" + v.get("legacy").get("signature").asText();
    assertTrue(verify(v.get("legacy").get("secret").asText(), body, legacy, now));
    assertFalse(verify(secret, body, legacy, now));
  }

  @Test
  void rejectsWrongSecretsTamperedBodiesAndBadHeaders() {
    assertFalse(verify("paysafe_webhook_test_wrong", body, header, now));
    assertFalse(verify(secret, tampered, header, now));
    assertFalse(verify(secret, body, null, now));
    assertFalse(verify(secret, body, "", now));
    assertFalse(verify(secret, body, "v1=" + v.get("signature").asText(), now));
    assertFalse(verify(secret, body, "t=abc,v1=" + v.get("signature").asText(), now));
    assertFalse(verify(secret, body, "t=" + ts, now));
  }

  @Test
  void toleranceInBothDirections() {
    assertFalse(verify(secret, body, header, v.get("nowExpired").asLong()));
    assertFalse(verify(secret, body, header, v.get("nowFuture").asLong()));
    assertTrue(
        Webhooks.verifySignature(
            List.of(secret), body, header, 1000, v.get("nowExpired").asLong()));
  }

  @Test
  void rotationAndSecretLists() {
    assertTrue(verify(secret, body, v.get("rotation").get("header").asText(), now));
    String second = "t=" + ts + ",v1=" + v.get("secondSecret").get("signature").asText();
    assertTrue(
        Webhooks.verifySignature(
            List.of(secret, v.get("secondSecret").get("secret").asText()), body, second, 300, now));
    assertFalse(verify(secret, body, second, now));
  }

  @Test
  void constructEventReturnsTypedEvent() {
    Event e = Webhooks.constructEvent(List.of(secret), body, header, 300, now);
    assertEquals("evt_01J7A9R5VKM4N5P6R7S8T9V0B6", e.id());
    assertEquals("payment.succeeded", e.type());
    assertFalse(e.livemode());
    assertEquals("pay_01J7A9Q0K3M4N5P6R7S8T9V0W1", e.payment().orElseThrow().id());
    assertEquals("succeeded", e.payment().orElseThrow().status());
    assertTrue(e.refund().isEmpty());
  }

  @Test
  void constructEventThrowsWithReasonAndWithoutSecret() {
    SignatureVerificationException mismatch =
        assertThrows(
            SignatureVerificationException.class,
            () -> Webhooks.constructEvent(List.of(secret), tampered, header, 300, now));
    assertEquals(SignatureVerificationException.SIGNATURE_MISMATCH, mismatch.getReason());
    assertFalse(mismatch.getMessage().contains(secret));
    assertFalse(mismatch.getMessage().contains(v.get("signature").asText()));
    SignatureVerificationException expired =
        assertThrows(
            SignatureVerificationException.class,
            () ->
                Webhooks.constructEvent(
                    List.of(secret), body, header, 300, v.get("nowExpired").asLong()));
    assertEquals(SignatureVerificationException.TIMESTAMP_OUTSIDE_TOLERANCE, expired.getReason());
    byte[] list = "[1,2,3]".getBytes(StandardCharsets.UTF_8);
    SignatureVerificationException payload =
        assertThrows(
            SignatureVerificationException.class,
            () ->
                Webhooks.constructEvent(
                    List.of(secret), list, Webhooks.sign(secret, list, ts), 300, now));
    assertEquals(SignatureVerificationException.INVALID_PAYLOAD, payload.getReason());
  }

  @Test
  void signReproducesTheHeader() {
    assertEquals(header, Webhooks.sign(secret, body, ts));
  }
}
