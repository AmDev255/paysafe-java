package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentLink(
    String id,
    String object,
    String url,
    String title,
    String description,
    String amountType,
    Long amount,
    Long minAmount,
    Long maxAmount,
    String currency,
    boolean collectName,
    boolean collectEmail,
    Long maxPayments,
    long paidCount,
    long paidAmount,
    String expiresAt,
    String status,
    String state,
    String successMessage,
    String redirectUrl,
    String logo,
    String logoUrl,
    String accentColor,
    boolean livemode,
    String createdAt,
    String updatedAt,
    @JsonIgnore ApiResponse lastResponse) {}
