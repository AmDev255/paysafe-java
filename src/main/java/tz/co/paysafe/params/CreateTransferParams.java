package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreateTransferParams {
  private String to;
  private Long amount;
  private String currency;
  private String note;

  public static CreateTransferParams of(String to, long amount) {
    return new CreateTransferParams().to(to).amount(amount);
  }

  public CreateTransferParams to(String v) {
    this.to = v;
    return this;
  }

  public CreateTransferParams amount(long v) {
    this.amount = v;
    return this;
  }

  public CreateTransferParams currency(String v) {
    this.currency = v;
    return this;
  }

  public CreateTransferParams note(String v) {
    this.note = v;
    return this;
  }

  public String getTo() {
    return to;
  }

  public Long getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public String getNote() {
    return note;
  }
}
