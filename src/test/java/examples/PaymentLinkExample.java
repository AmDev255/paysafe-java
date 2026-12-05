package examples;

import java.time.Duration;
import java.time.Instant;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.PaymentLink;
import tz.co.paysafe.params.CreatePaymentLinkParams;
import tz.co.paysafe.params.ListPaymentLinksParams;

/** Creates a hosted payment link, lists links, then pauses and archives the new one. */
public final class PaymentLinkExample {
  public static void main(String[] args) {
    PaySafe client = PaySafe.fromEnvironment();
    PaymentLink link =
        client
            .paymentLinks()
            .create(
                new CreatePaymentLinkParams()
                    .title("Workshop ticket")
                    .description("One seat, Saturday session")
                    .amount(25000)
                    .collectName(true)
                    .collectEmail(true)
                    .maxPayments(50)
                    .expiresAt(Instant.now().plus(Duration.ofDays(14)).toString()));
    System.out.println("Share this: " + link.url() + " (" + link.id() + ")");

    for (PaymentLink item :
        client.paymentLinks().list(new ListPaymentLinksParams().status("active").limit(10))) {
      System.out.println(
          item.id()
              + " "
              + item.title()
              + " paid "
              + item.paidCount()
              + "/"
              + (item.maxPayments() == null ? "∞" : item.maxPayments()));
    }

    PaymentLink paused = client.paymentLinks().pause(link.id());
    System.out.println("Paused: " + paused.status() + " state=" + paused.state());
    System.out.println("Archived: " + client.paymentLinks().archive(link.id()).status());
  }
}
