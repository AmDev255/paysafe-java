package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BalanceObject(
    String object,
    boolean livemode,
    List<Money> available,
    List<Money> pending,
    @JsonIgnore ApiResponse lastResponse) {

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Money(long amount, String currency) {}

  public long availableAmount(String currency) {
    return amountFor(available, currency);
  }

  public long pendingAmount(String currency) {
    return amountFor(pending, currency);
  }

  private static long amountFor(List<Money> items, String currency) {
    if (items == null) {
      return 0;
    }
    for (Money m : items) {
      if (currency.equals(m.currency())) {
        return m.amount();
      }
    }
    return 0;
  }
}
