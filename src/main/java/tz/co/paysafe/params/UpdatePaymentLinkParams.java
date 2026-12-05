package tz.co.paysafe.params;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Fields left unset are not sent. Use {@link #clearDescription()} style methods to send null and
 * clear a value.
 */
@JsonInclude(JsonInclude.Include.NON_ABSENT)
public final class UpdatePaymentLinkParams {
  private String title;
  private java.util.Optional<String> description;
  private java.util.Optional<Long> maxPayments;
  private java.util.Optional<String> expiresAt;
  private String status;
  private java.util.Optional<String> successMessage;
  private java.util.Optional<String> redirectUrl;
  private Boolean collectName;
  private Boolean collectEmail;
  private java.util.Optional<String> logo;
  private java.util.Optional<String> accentColor;

  public UpdatePaymentLinkParams title(String v) {
    this.title = v;
    return this;
  }

  public UpdatePaymentLinkParams description(String v) {
    this.description = java.util.Optional.ofNullable(v);
    return this;
  }

  public UpdatePaymentLinkParams clearDescription() {
    this.description = java.util.Optional.empty();
    return this;
  }

  public UpdatePaymentLinkParams maxPayments(long v) {
    this.maxPayments = java.util.Optional.of(v);
    return this;
  }

  public UpdatePaymentLinkParams clearMaxPayments() {
    this.maxPayments = java.util.Optional.empty();
    return this;
  }

  public UpdatePaymentLinkParams expiresAt(String v) {
    this.expiresAt = java.util.Optional.ofNullable(v);
    return this;
  }

  public UpdatePaymentLinkParams clearExpiresAt() {
    this.expiresAt = java.util.Optional.empty();
    return this;
  }

  /** active, paused or archived. */
  public UpdatePaymentLinkParams status(String v) {
    this.status = v;
    return this;
  }

  public UpdatePaymentLinkParams successMessage(String v) {
    this.successMessage = java.util.Optional.ofNullable(v);
    return this;
  }

  public UpdatePaymentLinkParams redirectUrl(String v) {
    this.redirectUrl = java.util.Optional.ofNullable(v);
    return this;
  }

  public UpdatePaymentLinkParams collectName(boolean v) {
    this.collectName = v;
    return this;
  }

  public UpdatePaymentLinkParams collectEmail(boolean v) {
    this.collectEmail = v;
    return this;
  }

  public UpdatePaymentLinkParams logo(String v) {
    this.logo = java.util.Optional.ofNullable(v);
    return this;
  }

  public UpdatePaymentLinkParams accentColor(String v) {
    this.accentColor = java.util.Optional.ofNullable(v);
    return this;
  }

  public String getTitle() {
    return title;
  }

  public java.util.Optional<String> getDescription() {
    return description;
  }

  public java.util.Optional<Long> getMaxPayments() {
    return maxPayments;
  }

  public java.util.Optional<String> getExpiresAt() {
    return expiresAt;
  }

  public String getStatus() {
    return status;
  }

  public java.util.Optional<String> getSuccessMessage() {
    return successMessage;
  }

  public java.util.Optional<String> getRedirectUrl() {
    return redirectUrl;
  }

  public Boolean getCollectName() {
    return collectName;
  }

  public Boolean getCollectEmail() {
    return collectEmail;
  }

  public java.util.Optional<String> getLogo() {
    return logo;
  }

  public java.util.Optional<String> getAccentColor() {
    return accentColor;
  }
}
