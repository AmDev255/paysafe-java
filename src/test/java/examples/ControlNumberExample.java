package examples;

import java.util.List;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.ControlNumber;
import tz.co.paysafe.params.CreateControlNumberParams;
import tz.co.paysafe.params.ListControlNumbersParams;

/**
 * Issues a control number for an invoice, reads it back with its payment entries, then cancels it.
 */
public final class ControlNumberExample {
  public static void main(String[] args) {
    PaySafe client = PaySafe.fromEnvironment();
    ControlNumber number =
        client
            .controlNumbers()
            .create(
                new CreateControlNumberParams()
                    .payerName("Amina Juma")
                    .payerPhone("+255712340000")
                    .payerReference("STU-2024-0091")
                    .title("Term 2 school fees")
                    .reference("INV-2026-0042")
                    .paymentType("fees")
                    .mode("instalment")
                    .amount(450000)
                    .expiresAt("2026-12-31")
                    .instalments(
                        List.of(
                            new CreateControlNumberParams.Instalment(
                                225000, "2026-11-30T00:00:00Z"),
                            new CreateControlNumberParams.Instalment(
                                225000, "2026-12-31T00:00:00Z"))));
    System.out.println(
        "Control number "
            + number.formatted()
            + " ("
            + number.id()
            + ") pay at "
            + number.payUrl());

    ControlNumber detail = client.controlNumbers().get(number.id());
    System.out.println(
        "Balance TZS "
            + detail.balance()
            + ", "
            + detail.entries().size()
            + " entries, "
            + detail.paymentStatus());
    for (ControlNumber.Entry e : detail.entries()) {
      System.out.println(
          "  " + e.paidAt() + " " + e.status() + " " + e.amount() + " via " + e.method());
    }
    for (ControlNumber item :
        client.controlNumbers().list(new ListControlNumbersParams().state("unpaid").limit(5))) {
      System.out.println(item.formatted() + " " + item.payer().name() + " owes " + item.balance());
    }
    System.out.println(
        "Cancelled: "
            + client
                .controlNumbers()
                .cancel(number.id(), "Issued in error during SDK example")
                .status());
  }
}
