package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.ConfigurationException;
import tz.co.paysafe.errors.InvalidRequestException;
import tz.co.paysafe.errors.ResponseTooLargeException;
import tz.co.paysafe.params.CreatePaymentParams;
import tz.co.paysafe.params.ListPaymentsParams;
import tz.co.paysafe.params.WebhookEndpointParams;

class SecurityTest {
  @ParameterizedTest
  @ValueSource(
      strings = {
        "../balance",
        "pay_1/cancel",
        "pay_1?limit=1",
        "pay_1#x",
        "pay%2F1",
        "pay 1",
        "pay_1\n",
        "",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
      })
  void idsThatCouldChangeThePathAreRejected(String id) {
    Support.Harness h = Support.client();
    assertThrows(InvalidRequestException.class, () -> h.client().payments().get(id));
    assertTrue(h.http().requests.isEmpty());
  }

  @Test
  void idsAndQueryValuesAreEncoded() {
    Support.Harness h = Support.client();
    h.http().json(200, (JsonNode) Support.successOf(Support.fixture("getPayment"))[1], null);
    h.client().payments().get("pay_01J7A9Q0K3M4N5P6R7S8T9V0W1");
    assertEquals(
        "https://api.test.invalid/v1/payments/pay_01J7A9Q0K3M4N5P6R7S8T9V0W1",
        h.http().last().uri().toString());
    h.http().json(200, (JsonNode) Support.successOf(Support.fixture("listPayments"))[1], null);
    h.client().payments().list(new ListPaymentsParams().reference("order&x=1 #2").limit(5));
    assertEquals("limit=5&reference=order%26x%3D1%20%232", h.http().last().uri().getRawQuery());
  }

  @ParameterizedTest
  @ValueSource(strings = {"abc\r\nX-Injected: 1", "abc\nX", "abc\u0000"})
  void headerInjectionIsRejected(String value) {
    assertThrows(
        InvalidRequestException.class,
        () -> RequestOptions.builder().header("X-Custom", value).build());
  }

  @Test
  void badKeysRequestIdsAndProtectedHeaders() {
    assertThrows(
        InvalidRequestException.class,
        () -> RequestOptions.builder().idempotencyKey("key\r\nX: 1").build());
    assertThrows(
        InvalidRequestException.class, () -> RequestOptions.builder().requestId("bad id").build());
    assertThrows(
        InvalidRequestException.class,
        () -> RequestOptions.builder().header("authorization", "Bearer other").build());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "http://api.paysafe.co.tz",
        "https://user:pass@api.paysafe.co.tz",
        "https://api.paysafe.co.tz/?x=1",
        "https://api.paysafe.co.tz/#x",
        "api.paysafe.co.tz",
        "https://api.paysafe.co.tz\n",
        "ftp://api.paysafe.co.tz"
      })
  void unsafeBaseUrlsAreRejected(String url) {
    assertThrows(
        ConfigurationException.class,
        () ->
            PaySafe.builder()
                .apiKey(Support.TEST_KEY)
                .baseUrl(url)
                .transport(new Support.FakeTransport())
                .build());
  }

  @Test
  void plainHttpOnlyForLoopbackOrOptIn() {
    Support.FakeTransport t = new Support.FakeTransport();
    PaySafe.builder()
        .apiKey(Support.TEST_KEY)
        .baseUrl("http://localhost:8088")
        .transport(t)
        .build();
    PaySafe.builder()
        .apiKey(Support.TEST_KEY)
        .baseUrl("http://api.internal")
        .allowInsecureHttp(true)
        .transport(t)
        .build();
    assertThrows(
        ConfigurationException.class,
        () -> PaySafe.builder().apiKey(Support.TEST_KEY + "\n").transport(t).build());
  }

  @Test
  void redirectsAreNeverFollowed() {
    Support.Harness h = Support.client();
    h.http().raw(302, new byte[0], Map.of("Location", "https://evil.invalid/steal"), false);
    ApiException e = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertEquals("unexpected_redirect", e.getCode());
    assertEquals(1, h.http().requests.size());
  }

  @Test
  void oversizedBodiesAndMetadataAreRejectedBeforeSending() {
    Support.Harness h = Support.client();
    assertThrows(
        InvalidRequestException.class,
        () ->
            h.client()
                .payments()
                .create(
                    CreatePaymentParams.of(10000, "+255712340000")
                        .metadata(Map.of("big", "b".repeat(70000)))));
    assertThrows(
        InvalidRequestException.class,
        () ->
            h.client()
                .payments()
                .create(
                    CreatePaymentParams.of(10000, "+255712340000")
                        .metadata(Map.of("x", "y".repeat(9000)))));
    assertTrue(h.http().requests.isEmpty());
  }

  @Test
  void amountsPhonesAndEnumsAreValidated() {
    Support.Harness h = Support.client();
    for (long amount : new long[] {0, 999, 10_000_001, -5}) {
      InvalidRequestException e =
          assertThrows(
              InvalidRequestException.class,
              () -> h.client().payments().create(CreatePaymentParams.of(amount, "+255712340000")));
      assertEquals("amount", e.getParam());
    }
    for (String phone :
        List.of(
            "0712340000",
            "+25571234000",
            "+255 712 340 000",
            "+1255712340000",
            "+255712340000\n")) {
      InvalidRequestException e =
          assertThrows(
              InvalidRequestException.class,
              () -> h.client().payments().create(CreatePaymentParams.of(10000, phone)));
      assertEquals("customer.phone", e.getParam());
    }
    assertThrows(
        InvalidRequestException.class,
        () ->
            h.client()
                .payments()
                .create(CreatePaymentParams.of(10000, "+255712340000").channel("paypal")));
    assertThrows(
        InvalidRequestException.class,
        () ->
            h.client()
                .webhookEndpoints()
                .create(WebhookEndpointParams.of("http://merchant.example/hook")));
    assertThrows(
        InvalidRequestException.class,
        () -> h.client().payments().list(new ListPaymentsParams().cursor("c".repeat(201))));
  }

  @Test
  void oversizedResponsesAreRefusedWithoutRetry() {
    Support.Harness h = Support.client();
    h.http()
        .raw(200, "x".getBytes(StandardCharsets.UTF_8), Map.of("Content-Length", "16777217"), true);
    assertThrows(ResponseTooLargeException.class, () -> h.client().balance().get());
    assertEquals(1, h.http().requests.size());
  }

  @Test
  void nonJsonErrorBodiesAreTruncatedAndKeyNeverLeaks() {
    Support.Harness h = Support.client(0);
    h.http()
        .raw(
            400,
            "<b>".repeat(5000).getBytes(StandardCharsets.UTF_8),
            Map.of("Content-Type", "text/html"),
            false);
    ApiException e = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertEquals("unknown", e.getCode());
    assertTrue(((String) e.getDetails().get("raw")).length() <= 4096);
    assertFalse(e.toString().contains(Support.TEST_KEY));
    assertFalse(e.getHeaders().toString().contains(Support.TEST_KEY));
  }

  @Test
  void webhookInputSizesAreBounded() {
    JsonNode v = Support.fixture("webhook-vector");
    assertFalse(
        Webhooks.verifySignature(
            List.of(v.get("secret").asText()),
            "x".repeat(1048577).getBytes(StandardCharsets.UTF_8),
            v.get("header").asText(),
            300,
            v.get("nowValid").asLong()));
    assertFalse(
        Webhooks.verifySignature(
            List.of(v.get("secret").asText()),
            v.get("body").asText().getBytes(StandardCharsets.UTF_8),
            "t".repeat(5000),
            300,
            v.get("nowValid").asLong()));
  }
}
