package tz.co.paysafe.params;

public final class ListRefundsParams extends ListParams<ListRefundsParams> {
  private String payment;
  private String status;

  public ListRefundsParams payment(String v) {
    this.payment = v;
    return this;
  }

  public ListRefundsParams status(String v) {
    this.status = v;
    return this;
  }

  public String getPayment() {
    return payment;
  }

  public String getStatus() {
    return status;
  }
}
