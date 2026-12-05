package examples;

import java.time.Duration;
import java.time.Instant;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.ListPaymentsParams;

/** Lists succeeded payments from the last 7 days, walking every page. */
public final class ListPayments {
  public static void main(String[] args) {
    PaySafe client = PaySafe.fromEnvironment();
    Page<Payment> page =
        client
            .payments()
            .list(
                new ListPaymentsParams()
                    .status("succeeded")
                    .createdGte(Instant.now().minus(Duration.ofDays(7)))
                    .limit(50));
    long total = 0;
    for (Payment p : page.autoPagingIterable()) {
      System.out.println(
          p.createdAt()
              + " "
              + p.id()
              + " TZS "
              + p.amount()
              + " "
              + (p.reference() == null ? "" : p.reference()));
      total += p.amount();
    }
    System.out.println("Total: TZS " + total);
  }
}
