package examples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.WaitOptions;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.PollingTimeoutException;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.CreatePaymentParams;

/**
 * Creates a TZS 10,000 payment with a persisted idempotency key, then polls until it is terminal.
 * Sandbox suffixes: 0000 succeeds, 1111 is declined, 4444 expires.
 */
public final class CreatePayment {
  public static void main(String[] args) throws IOException {
    String phone = args.length > 0 ? args[0] : "+255712340000";
    String orderId = "order-" + UUID.randomUUID().toString().substring(0, 8);

    // Store the key with the order before sending, so a crash and restart reuses it instead of
    // charging twice.
    Path keyFile = Path.of(System.getProperty("java.io.tmpdir"), "paysafe-" + orderId + ".key");
    String key = Files.exists(keyFile) ? Files.readString(keyFile) : orderId + "-attempt-1";
    Files.writeString(keyFile, key);

    PaySafe client = PaySafe.fromEnvironment();
    try {
      Payment payment =
          client
              .payments()
              .create(
                  CreatePaymentParams.of(10000, phone)
                      .currency("TZS")
                      .customer(
                          new CreatePaymentParams.CustomerParams().phone(phone).name("Amina Juma"))
                      .reference(orderId)
                      .description("Order " + orderId)
                      .metadata(Map.of("order_id", orderId)),
                  RequestOptions.idempotencyKey(key));
      System.out.println(
          "Created "
              + payment.id()
              + " status="
              + payment.status()
              + " (HTTP "
              + payment.lastResponse().status()
              + (payment.lastResponse().idempotentReplayed() ? ", replayed" : "")
              + ")");

      Payment done =
          client
              .payments()
              .waitForTerminal(
                  payment.id(), WaitOptions.defaults().onUpdate(s -> System.out.println("  " + s)));
      if (done.isSuccessful()) {
        System.out.println(
            "Paid: amount " + done.amount() + " fee " + done.fee() + " net " + done.net());
      } else {
        System.out.println(
            "Not paid: "
                + done.status()
                + " "
                + (done.failure() != null ? done.failure().code() : ""));
      }
    } catch (PollingTimeoutException e) {
      System.out.println("Still pending after the timeout; rely on the webhook");
    } catch (ApiException e) {
      System.err.println("API error " + e);
      System.exit(1);
    } finally {
      Files.deleteIfExists(keyFile);
    }
  }
}
