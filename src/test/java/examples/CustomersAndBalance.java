package examples;

import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.BalanceObject;
import tz.co.paysafe.models.Customer;
import tz.co.paysafe.models.Transaction;
import tz.co.paysafe.params.ListCustomersParams;
import tz.co.paysafe.params.ListParams;

/** Reads the balance, the latest ledger entries and recent customers. */
public final class CustomersAndBalance {
  public static void main(String[] args) {
    PaySafe client = PaySafe.fromEnvironment();
    BalanceObject balance = client.balance().get();
    System.out.println(
        "Available TZS "
            + balance.availableAmount("TZS")
            + ", pending TZS "
            + balance.pendingAmount("TZS"));
    for (Transaction tx : client.balance().transactions(new ListParams.Simple().limit(5))) {
      System.out.printf(
          "%s %-6s %-9s %8d → %d%n",
          tx.createdAt(), tx.direction(), tx.bucket(), tx.amount(), tx.balanceAfter());
    }
    for (Customer c : client.customers().list(new ListCustomersParams().limit(5))) {
      System.out.println(
          c.id() + " " + c.phone() + " paid " + c.paymentCount() + " times, TZS " + c.totalPaid());
    }
  }
}
