package examples;

import java.time.LocalDate;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.errors.InsufficientFundsException;
import tz.co.paysafe.models.Transfer;
import tz.co.paysafe.params.CreateTransferParams;
import tz.co.paysafe.params.ListParams;

/**
 * Sends TZS 5,000 to another PaySafe project by handle and lists recent transfers. Usage:
 * examples.TransferExample <handle>
 */
public final class TransferExample {
  public static void main(String[] args) {
    if (args.length < 1) {
      System.err.println("usage: examples.TransferExample <recipient handle>");
      System.exit(2);
    }
    String to = args[0];
    PaySafe client = PaySafe.fromEnvironment();
    try {
      Transfer transfer =
          client
              .transfers()
              .create(
                  CreateTransferParams.of(to, 5000).note("Shared delivery cost"),
                  RequestOptions.idempotencyKey("transfer-" + to + "-" + LocalDate.now()));
      System.out.println(
          "Transfer "
              + transfer.id()
              + " "
              + transfer.status()
              + " to "
              + transfer.to().name()
              + " ("
              + transfer.to().organization()
              + ")");
      if (!transfer.isTerminal()) {
        System.out.println(
            "Review finished: " + client.transfers().waitForTerminal(transfer.id()).status());
      }
    } catch (InsufficientFundsException e) {
      System.out.println("Not enough available balance (have " + e.getAvailable() + ")");
    }
    for (Transfer item : client.transfers().list(new ListParams.Simple().limit(5))) {
      System.out.println(
          item.createdAt() + " " + item.direction() + " " + item.amount() + " " + item.status());
    }
  }
}
