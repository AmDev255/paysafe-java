package tz.co.paysafe.params;

import java.time.Instant;

public final class ListPaymentsParams extends ListParams<ListPaymentsParams> {
  private String status;
  private String reference;
  private String customerPhone;
  private Instant createdGte;
  private Instant createdLte;

  public ListPaymentsParams status(String status) {
    this.status = status;
    return this;
  }

  public ListPaymentsParams reference(String reference) {
    this.reference = reference;
    return this;
  }

  public ListPaymentsParams customerPhone(String phone) {
    this.customerPhone = phone;
    return this;
  }

  public ListPaymentsParams createdGte(Instant at) {
    this.createdGte = at;
    return this;
  }

  public ListPaymentsParams createdLte(Instant at) {
    this.createdLte = at;
    return this;
  }

  public String getStatus() {
    return status;
  }

  public String getReference() {
    return reference;
  }

  public String getCustomerPhone() {
    return customerPhone;
  }

  public Instant getCreatedGte() {
    return createdGte;
  }

  public Instant getCreatedLte() {
    return createdLte;
  }
}
