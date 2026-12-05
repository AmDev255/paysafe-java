package examples;

import tz.co.paysafe.PaySafe;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.models.BalanceObject;

/**
 * Proves the key works with a read-only call. Run: PAYSAFE_SECRET_KEY=paysafe_test_... java -cp ...
 * examples.Auth
 */
public final class Auth {
  public static void main(String[] args) {
    try {
      PaySafe client = PaySafe.fromEnvironment();
      BalanceObject balance = client.balance().get();
      System.out.println("Environment : " + client.environment());
      System.out.println("Available   : TZS " + balance.availableAmount("TZS"));
      System.out.println("Pending     : TZS " + balance.pendingAmount("TZS"));
      if (balance.lastResponse().rateLimit() != null) {
        System.out.println(
            "Rate limit  : "
                + balance.lastResponse().rateLimit().remaining()
                + " remaining of "
                + balance.lastResponse().rateLimit().limit());
      }
      System.out.println("Request id  : " + balance.lastResponse().requestId());
    } catch (ApiException e) {
      System.err.println("API error " + e);
      System.exit(1);
    }
  }
}
