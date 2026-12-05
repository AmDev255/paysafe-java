package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import tz.co.paysafe.errors.InvalidStateException;
import tz.co.paysafe.errors.NotFoundException;
import tz.co.paysafe.errors.ValidationException;
import tz.co.paysafe.models.BalanceObject;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.models.WebhookEndpoint;
import tz.co.paysafe.params.CreatePaymentParams;
import tz.co.paysafe.params.ListCustomersParams;
import tz.co.paysafe.params.ListEventsParams;
import tz.co.paysafe.params.ListParams;
import tz.co.paysafe.params.ListPaymentsParams;
import tz.co.paysafe.params.WebhookEndpointParams;

/**
 * Runs against the real sandbox when PAYSAFE_SECRET_KEY holds a paysafe_test_ key. Never uses a
 * live key.
 */
@EnabledIfEnvironmentVariable(named = "PAYSAFE_SECRET_KEY", matches = "paysafe_test_.*")
class IntegrationTest {
  private static PaySafe client;

  @BeforeAll
  static void setUp() {
    client = PaySafe.fromEnvironment();
    assertEquals(Environment.TEST, client.environment());
  }

  private static String token() {
    return UUID.randomUUID().toString().substring(0, 8);
  }

  @Test
  void balanceAndTransactions() {
    BalanceObject b = client.balance().get();
    assertFalse(b.livemode());
    assertNotNull(b.lastResponse().requestId());
    assertTrue(client.balance().transactions(new ListParams.Simple().limit(5)).size() <= 5);
  }

  @Test
  void paymentLifecycle() {
    Payment p =
        client
            .payments()
            .create(
                CreatePaymentParams.of(10000, "+255712340000").reference("sdk-java-" + token()));
    assertEquals(202, p.lastResponse().status());
    Payment done =
        client
            .payments()
            .waitForTerminal(p.id(), WaitOptions.defaults().timeout(Duration.ofSeconds(60)));
    assertEquals("succeeded", done.status());

    Payment declined = client.payments().create(CreatePaymentParams.of(10000, "+255712341111"));
    Payment failed =
        client
            .payments()
            .waitForTerminal(declined.id(), WaitOptions.defaults().timeout(Duration.ofSeconds(60)));
    assertEquals("failed", failed.status());
    assertEquals("customer_declined", failed.failure().code());

    assertTrue(client.payments().list(new ListPaymentsParams().limit(3)).size() > 0);
    assertEquals(p.id(), client.payments().get(p.id()).id());
    assertThrows(InvalidStateException.class, () -> client.payments().cancel(p.id()));
  }

  @Test
  void validationAndNotFound() {
    assertThrows(
        ValidationException.class,
        () ->
            client.request(
                "POST",
                "/v1/payments",
                null,
                Map.of("amount", 5),
                RequestOptions.idempotencyKey("sdk-java-bad-" + token())));
    assertThrows(
        NotFoundException.class, () -> client.payments().get("pay_00000000000000000000000000"));
  }

  @Test
  void webhookEndpointRoundTrip() {
    WebhookEndpoint created =
        client
            .webhookEndpoints()
            .create(
                WebhookEndpointParams.of("https://example.com/paysafe/" + token())
                    .events(List.of("payment.succeeded")));
    assertTrue(created.secret().startsWith("paysafe_webhook_"));
    assertEquals(
        "DISABLED",
        client
            .webhookEndpoints()
            .update(created.id(), new WebhookEndpointParams().status("DISABLED"))
            .status());
    assertTrue(
        client.webhookEndpoints().list().stream().anyMatch(e -> e.id().equals(created.id())));
    client.webhookEndpoints().delete(created.id());
    assertThrows(NotFoundException.class, () -> client.webhookEndpoints().get(created.id()));
  }

  @Test
  void eventsAndCustomers() {
    for (var e : client.events().list(new ListEventsParams().limit(2))) {
      assertEquals(e.id(), client.events().get(e.id()).id());
    }
    for (var c : client.customers().list(new ListCustomersParams().limit(2))) {
      assertEquals(c.id(), client.customers().get(c.id()).id());
    }
  }
}
