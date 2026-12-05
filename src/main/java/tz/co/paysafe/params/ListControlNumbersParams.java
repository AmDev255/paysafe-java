package tz.co.paysafe.params;

public final class ListControlNumbersParams extends ListParams<ListControlNumbersParams> {
  private String status;
  private String state;
  private String batch;
  private String customer;
  private String q;

  public ListControlNumbersParams status(String v) {
    this.status = v;
    return this;
  }

  public ListControlNumbersParams state(String v) {
    this.state = v;
    return this;
  }

  public ListControlNumbersParams batch(String v) {
    this.batch = v;
    return this;
  }

  public ListControlNumbersParams customer(String v) {
    this.customer = v;
    return this;
  }

  public ListControlNumbersParams q(String v) {
    this.q = v;
    return this;
  }

  public String getStatus() {
    return status;
  }

  public String getState() {
    return state;
  }

  public String getBatch() {
    return batch;
  }

  public String getCustomer() {
    return customer;
  }

  public String getQ() {
    return q;
  }
}
