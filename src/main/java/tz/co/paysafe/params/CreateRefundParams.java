package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreateRefundParams {
  private String payment;
  private Long amount;
  private String reason;
  private Map<String, Object> metadata;

  public static CreateRefundParams of(String paymentId) {
    return new CreateRefundParams().payment(paymentId);
  }

  public CreateRefundParams payment(String v) {
    this.payment = v;
    return this;
  }

  /** Omit to refund the remaining balance. */
  public CreateRefundParams amount(long v) {
    this.amount = v;
    return this;
  }

  /** requested_by_customer, duplicate, fraudulent or other. */
  public CreateRefundParams reason(String v) {
    this.reason = v;
    return this;
  }

  public CreateRefundParams metadata(Map<String, Object> v) {
    this.metadata = v;
    return this;
  }

  public String getPayment() {
    return payment;
  }

  public Long getAmount() {
    return amount;
  }

  public String getReason() {
    return reason;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }
}
