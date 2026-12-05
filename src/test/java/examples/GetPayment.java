package examples;

import tz.co.paysafe.PaySafe;
import tz.co.paysafe.errors.NotFoundException;
import tz.co.paysafe.models.Payment;

/** Retrieves a payment by id and waits for a terminal state. Usage: examples.GetPayment pay_... */
public final class GetPayment {
  public static void main(String[] args) {
    if (args.length < 1) {
      System.err.println("usage: examples.GetPayment <payment id>");
      System.exit(2);
    }
    PaySafe client = PaySafe.fromEnvironment();
    try {
      Payment payment = client.payments().get(args[0]);
      System.out.println(
          payment.id()
              + " "
              + payment.status()
              + " TZS "
              + payment.amount()
              + " for "
              + payment.customer().phone());
      if (!payment.isTerminal()) {
        payment = client.payments().waitForTerminal(payment.id());
        System.out.println("Final status: " + payment.status());
      }
    } catch (NotFoundException e) {
      System.err.println("No such payment in this project and environment");
      System.exit(1);
    }
  }
}
