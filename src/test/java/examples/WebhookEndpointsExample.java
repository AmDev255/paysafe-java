package examples;

import java.util.List;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.WebhookEndpoint;
import tz.co.paysafe.params.WebhookEndpointParams;

/**
 * Registers a webhook endpoint, stores its secret, disables it and deletes it again. Usage:
 * examples.WebhookEndpointsExample https://...
 */
public final class WebhookEndpointsExample {
  public static void main(String[] args) {
    if (args.length < 1) {
      System.err.println("usage: examples.WebhookEndpointsExample <https url>");
      System.exit(2);
    }
    PaySafe client = PaySafe.fromEnvironment();
    WebhookEndpoint endpoint =
        client
            .webhookEndpoints()
            .create(
                WebhookEndpointParams.of(args[0])
                    .description("Order fulfilment")
                    .events(List.of("payment.succeeded", "payment.failed", "refund.succeeded")));
    // The secret is returned once. Put it in your secret store as PAYSAFE_WEBHOOK_SECRET.
    System.out.println(
        "Endpoint "
            + endpoint.id()
            + " created; secret starts with "
            + endpoint.secret().substring(0, 20)
            + "…");
    for (WebhookEndpoint item : client.webhookEndpoints().list()) {
      System.out.println(
          item.id() + " " + item.status() + " " + item.url() + " streak=" + item.failureStreak());
    }
    System.out.println(
        "Now "
            + client
                .webhookEndpoints()
                .update(endpoint.id(), new WebhookEndpointParams().status("DISABLED"))
                .status());
    client.webhookEndpoints().delete(endpoint.id());
    System.out.println("Deleted");
  }
}
