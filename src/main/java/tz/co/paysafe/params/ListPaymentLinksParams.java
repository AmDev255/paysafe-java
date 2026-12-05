package tz.co.paysafe.params;

public final class ListPaymentLinksParams extends ListParams<ListPaymentLinksParams> {
  private String status;

  public ListPaymentLinksParams status(String v) {
    this.status = v;
    return this;
  }

  public String getStatus() {
    return status;
  }
}
