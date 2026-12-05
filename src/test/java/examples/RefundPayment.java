package examples;

import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.errors.InsufficientFundsException;
import tz.co.paysafe.errors.InvalidStateException;
import tz.co.paysafe.models.Refund;
import tz.co.paysafe.params.CreateRefundParams;

/**
 * Refunds part of a succeeded payment and waits for the result. Usage: examples.RefundPayment
 * pay_... [amount]
 */
public final class RefundPayment {
  public static void main(String[] args) {
    if (args.length < 1) {
      System.err.println("usage: examples.RefundPayment <payment id> [amount]");
      System.exit(2);
    }
    CreateRefundParams params = CreateRefundParams.of(args[0]).reason("requested_by_customer");
    if (args.length > 1) {
      params.amount(Long.parseLong(args[1]));
    }
    PaySafe client = PaySafe.fromEnvironment();
    try {
      Refund refund =
          client
              .refunds()
              .create(params, RequestOptions.idempotencyKey("refund-" + args[0] + "-1"));
      System.out.println("Refund " + refund.id() + " " + refund.status());
      Refund done = client.refunds().waitForTerminal(refund.id());
      System.out.println(
          "Final: "
              + done.status()
              + " "
              + (done.failureReason() == null ? "" : done.failureReason()));
    } catch (InsufficientFundsException e) {
      System.out.println(
          "Not enough available balance: have " + e.getAvailable() + ", need " + e.getRequested());
    } catch (InvalidStateException e) {
      System.out.println("Cannot refund: " + e.getMessage());
    }
  }
}
