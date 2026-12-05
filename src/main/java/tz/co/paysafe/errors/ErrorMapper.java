package tz.co.paysafe.errors;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Json;
import tz.co.paysafe.RateLimit;

/** Builds the right ApiException subclass from a response. */
public final class ErrorMapper {
  private ErrorMapper() {}

  public static ApiException fromResponse(ApiResponse response) {
    JsonNode root = Json.tree(response.body());
    JsonNode error = root != null && root.isObject() ? root.get("error") : null;
    String code = "unknown";
    String message = "HTTP " + response.status() + " from the PaySafe API";
    String requestId = response.requestId();
    String param = null;
    Map<String, Object> details = null;
    String docUrl = null;
    if (error != null && error.isObject()) {
      if (error.path("code").isTextual()) {
        code = error.get("code").asText();
      }
      if (error.path("message").isTextual()) {
        message = error.get("message").asText();
      }
      if (error.path("request_id").isTextual()) {
        requestId = error.get("request_id").asText();
      }
      if (error.path("param").isTextual()) {
        param = error.get("param").asText();
      }
      if (error.path("details").isObject()) {
        details =
            Json.mapper()
                .convertValue(
                    error.get("details"),
                    Json.mapper()
                        .getTypeFactory()
                        .constructMapType(Map.class, String.class, Object.class));
      }
      if (error.path("doc_url").isTextual()) {
        docUrl = error.get("doc_url").asText();
      }
    } else if (response.body().length > 0) {
      String raw = response.bodyAsString();
      details = Map.of("raw", raw.length() > 4096 ? raw.substring(0, 4096) : raw);
    }
    return build(
        response.status(),
        code,
        message,
        requestId,
        param,
        details,
        docUrl,
        response.headers(),
        response.retryAfter(),
        response.rateLimit());
  }

  public static ApiException build(
      int status,
      String code,
      String message,
      String requestId,
      String param,
      Map<String, Object> details,
      String docUrl,
      Map<String, String> headers,
      Integer retryAfter,
      RateLimit rateLimit) {
    switch (code) {
      case "validation_error":
        return new ValidationException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "authentication_error":
        return new AuthenticationException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "permission_error":
        return new PermissionException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "feature_disabled":
        return new FeatureDisabledException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "not_found":
        return new NotFoundException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "insufficient_funds":
        return new InsufficientFundsException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "conflict":
        return new ConflictException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "idempotency_conflict":
        return new IdempotencyConflictException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "idempotency_in_progress":
        return new IdempotencyInProgressException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "invalid_state":
        return new InvalidStateException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "rate_limited":
        return new RateLimitException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "provider_error":
        return new ProviderException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "provider_unavailable":
        return new ProviderUnavailableException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case "service_unavailable":
        return new ServiceUnavailableException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      default:
        break;
    }
    switch (status) {
      case 400:
        return new ValidationException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 401:
        return new AuthenticationException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 402:
        return new InsufficientFundsException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 403:
        return new PermissionException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 404:
        return new NotFoundException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 409:
        return new ConflictException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 429:
        return new RateLimitException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      case 503:
        return new ServiceUnavailableException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
      default:
        if (status >= 500) {
          return new InternalException(
              status,
              code,
              message,
              requestId,
              param,
              details,
              docUrl,
              headers,
              retryAfter,
              rateLimit);
        }
        return new ApiException(
            status,
            code,
            message,
            requestId,
            param,
            details,
            docUrl,
            headers,
            retryAfter,
            rateLimit);
    }
  }
}
