package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public final class CreatePaymentLinkParams {
  private String title;
  private String description;
  private Long amount;
  private Long minAmount;
  private Long maxAmount;
  private String currency;
  private Boolean collectName;
  private Boolean collectEmail;
  private Long maxPayments;
  private String expiresAt;
  private String successMessage;
  private String redirectUrl;
  private String logo;
  private String accentColor;

  public CreatePaymentLinkParams title(String v) {
    this.title = v;
    return this;
  }

  public CreatePaymentLinkParams description(String v) {
    this.description = v;
    return this;
  }

  public CreatePaymentLinkParams amount(long v) {
    this.amount = v;
    return this;
  }

  public CreatePaymentLinkParams minAmount(long v) {
    this.minAmount = v;
    return this;
  }

  public CreatePaymentLinkParams maxAmount(long v) {
    this.maxAmount = v;
    return this;
  }

  public CreatePaymentLinkParams currency(String v) {
    this.currency = v;
    return this;
  }

  public CreatePaymentLinkParams collectName(boolean v) {
    this.collectName = v;
    return this;
  }

  public CreatePaymentLinkParams collectEmail(boolean v) {
    this.collectEmail = v;
    return this;
  }

  public CreatePaymentLinkParams maxPayments(long v) {
    this.maxPayments = v;
    return this;
  }

  /** RFC 3339 timestamp. */
  public CreatePaymentLinkParams expiresAt(String v) {
    this.expiresAt = v;
    return this;
  }

  public CreatePaymentLinkParams successMessage(String v) {
    this.successMessage = v;
    return this;
  }

  public CreatePaymentLinkParams redirectUrl(String v) {
    this.redirectUrl = v;
    return this;
  }

  public CreatePaymentLinkParams logo(String v) {
    this.logo = v;
    return this;
  }

  public CreatePaymentLinkParams accentColor(String v) {
    this.accentColor = v;
    return this;
  }

  public String getTitle() {
    return title;
  }

  public String getDescription() {
    return description;
  }

  public Long getAmount() {
    return amount;
  }

  public Long getMinAmount() {
    return minAmount;
  }

  public Long getMaxAmount() {
    return maxAmount;
  }

  public String getCurrency() {
    return currency;
  }

  public Boolean getCollectName() {
    return collectName;
  }

  public Boolean getCollectEmail() {
    return collectEmail;
  }

  public Long getMaxPayments() {
    return maxPayments;
  }

  public String getExpiresAt() {
    return expiresAt;
  }

  public String getSuccessMessage() {
    return successMessage;
  }

  public String getRedirectUrl() {
    return redirectUrl;
  }

  public String getLogo() {
    return logo;
  }

  public String getAccentColor() {
    return accentColor;
  }
}
