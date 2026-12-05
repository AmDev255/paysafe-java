package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreateTopupParams {
  private Long amount;
  private String phone;
  private Boolean prompt;
  private String currency;
  private String reference;
  private String description;
  private Integer expiresIn;

  public static CreateTopupParams of(long amount, String phone) {
    return new CreateTopupParams().amount(amount).phone(phone);
  }

  /** Whole TZS, 1,000 to 10,000,000. */
  public CreateTopupParams amount(long amount) {
    this.amount = amount;
    return this;
  }

  /** The payer's mobile number. */
  public CreateTopupParams phone(String phone) {
    this.phone = phone;
    return this;
  }

  /** Push a mobile-money prompt to the phone (API default true); false opens the order only. */
  public CreateTopupParams prompt(boolean prompt) {
    this.prompt = prompt;
    return this;
  }

  public CreateTopupParams currency(String currency) {
    this.currency = currency;
    return this;
  }

  public CreateTopupParams reference(String reference) {
    this.reference = reference;
    return this;
  }

  public CreateTopupParams description(String description) {
    this.description = description;
    return this;
  }

  /** Seconds until an unpaid top-up expires, 60 to 86400 (API default 1800). */
  public CreateTopupParams expiresIn(int expiresIn) {
    this.expiresIn = expiresIn;
    return this;
  }

  public Long getAmount() {
    return amount;
  }

  public String getPhone() {
    return phone;
  }

  public Boolean getPrompt() {
    return prompt;
  }

  public String getCurrency() {
    return currency;
  }

  public String getReference() {
    return reference;
  }

  public String getDescription() {
    return description;
  }

  public Integer getExpiresIn() {
    return expiresIn;
  }
}
