package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreateControlNumberParams {
  private String payerName;
  private String payerPhone;
  private String payerEmail;
  private String payerReference;
  private String title;
  private String description;
  private String reference;
  private String paymentType;
  private String mode;
  private Long amount;
  private String currency;
  private String expiresAt;
  private String notes;
  private List<Instalment> instalments;
  private Map<String, Object> metadata;
  private String image;

  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Instalment(long amount, String dueAt) {}

  public CreateControlNumberParams payerName(String v) {
    this.payerName = v;
    return this;
  }

  public CreateControlNumberParams payerPhone(String v) {
    this.payerPhone = v;
    return this;
  }

  public CreateControlNumberParams payerEmail(String v) {
    this.payerEmail = v;
    return this;
  }

  public CreateControlNumberParams payerReference(String v) {
    this.payerReference = v;
    return this;
  }

  public CreateControlNumberParams title(String v) {
    this.title = v;
    return this;
  }

  public CreateControlNumberParams description(String v) {
    this.description = v;
    return this;
  }

  public CreateControlNumberParams reference(String v) {
    this.reference = v;
    return this;
  }

  public CreateControlNumberParams paymentType(String v) {
    this.paymentType = v;
    return this;
  }

  /** full or instalment. */
  public CreateControlNumberParams mode(String v) {
    this.mode = v;
    return this;
  }

  public CreateControlNumberParams amount(long v) {
    this.amount = v;
    return this;
  }

  public CreateControlNumberParams currency(String v) {
    this.currency = v;
    return this;
  }

  /** RFC 3339 instant or YYYY-MM-DD. */
  public CreateControlNumberParams expiresAt(String v) {
    this.expiresAt = v;
    return this;
  }

  public CreateControlNumberParams notes(String v) {
    this.notes = v;
    return this;
  }

  public CreateControlNumberParams instalments(List<Instalment> v) {
    this.instalments = v;
    return this;
  }

  public CreateControlNumberParams metadata(Map<String, Object> v) {
    this.metadata = v;
    return this;
  }

  public CreateControlNumberParams image(String v) {
    this.image = v;
    return this;
  }

  public String getPayerName() {
    return payerName;
  }

  public String getPayerPhone() {
    return payerPhone;
  }

  public String getPayerEmail() {
    return payerEmail;
  }

  public String getPayerReference() {
    return payerReference;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public String getReference() {
    return reference;
  }

  public String getPaymentType() {
    return paymentType;
  }

  public String getMode() {
    return mode;
  }

  public Long getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public String getExpiresAt() {
    return expiresAt;
  }

  public String getNotes() {
    return notes;
  }

  public List<Instalment> getInstalments() {
    return instalments;
  }

  public Map<String, Object> getMetadata() {
    return metadata;
  }

  public String getImage() {
    return image;
  }
}
