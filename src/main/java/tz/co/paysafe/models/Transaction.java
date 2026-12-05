package tz.co.paysafe.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;
import tz.co.paysafe.ApiResponse;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Transaction(
    String id,
    String object,
    String type,
    String direction,
    String bucket,
    long amount,
    long balanceAfter,
    String currency,
    Map<String, Object> source,
    String description,
    String createdAt,
    @JsonIgnore ApiResponse lastResponse) {}
