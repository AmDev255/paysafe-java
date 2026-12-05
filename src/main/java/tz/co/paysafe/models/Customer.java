package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Customer(
    String id,
    String object,
    String phone,
    String name,
    String email,
    Long totalPaid,
    Long paymentCount,
    String firstSeenAt,
    String lastSeenAt,
    @JsonIgnore ApiResponse lastResponse) {}
