package tz.co.paysafe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.AuthenticationException;
import tz.co.paysafe.errors.ConflictException;
import tz.co.paysafe.errors.FeatureDisabledException;
import tz.co.paysafe.errors.IdempotencyConflictException;
import tz.co.paysafe.errors.IdempotencyInProgressException;
import tz.co.paysafe.errors.InsufficientFundsException;
import tz.co.paysafe.errors.InternalException;
import tz.co.paysafe.errors.InvalidStateException;
import tz.co.paysafe.errors.NotFoundException;
import tz.co.paysafe.errors.PermissionException;
import tz.co.paysafe.errors.ProviderException;
import tz.co.paysafe.errors.ProviderUnavailableException;
import tz.co.paysafe.errors.RateLimitException;
import tz.co.paysafe.errors.ServiceUnavailableException;
import tz.co.paysafe.errors.ValidationException;

class ErrorsTest {
  static Stream<Arguments> codes() {
    return Stream.of(
        Arguments.of(400, "validation_error", ValidationException.class, false),
        Arguments.of(401, "authentication_error", AuthenticationException.class, false),
        Arguments.of(403, "permission_error", PermissionException.class, false),
        Arguments.of(403, "feature_disabled", FeatureDisabledException.class, false),
        Arguments.of(404, "not_found", NotFoundException.class, false),
        Arguments.of(402, "insufficient_funds", InsufficientFundsException.class, false),
        Arguments.of(409, "conflict", ConflictException.class, false),
        Arguments.of(409, "idempotency_conflict", IdempotencyConflictException.class, false),
        Arguments.of(409, "idempotency_in_progress", IdempotencyInProgressException.class, true),
        Arguments.of(409, "invalid_state", InvalidStateException.class, false),
        Arguments.of(429, "rate_limited", RateLimitException.class, true),
        Arguments.of(502, "provider_error", ProviderException.class, false),
        Arguments.of(503, "provider_unavailable", ProviderUnavailableException.class, true),
        Arguments.of(503, "service_unavailable", ServiceUnavailableException.class, true),
        Arguments.of(500, "internal_error", InternalException.class, true));
  }

  @ParameterizedTest
  @MethodSource("codes")
  void everyDocumentedCodeMapsToItsClass(
      int status, String code, Class<? extends ApiException> type, boolean retryable) {
    Support.Harness h = Support.client(0);
    String body =
        "{\"error\":{\"code\":\""
            + code
            + "\",\"message\":\"m\",\"request_id\":\"req_1\",\"param\":\"amount\",\"details\":{\"scope\":\"api:key\"},\"doc_url\":\"https://paysafe.co.tz/docs/errors#"
            + code
            + "\"}}";
    h.http().json(status, body, Map.of("Retry-After", "3"));
    ApiException e = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertInstanceOf(type, e);
    assertEquals(status, e.getStatus());
    assertEquals(code, e.getCode());
    assertEquals("req_1", e.getRequestId());
    assertEquals("amount", e.getParam());
    assertEquals("api:key", e.getDetails().get("scope"));
    assertEquals(3, e.getRetryAfter());
    assertEquals(retryable, e.isRetryable());
    assertTrue(e.toString().contains(code));
  }

  @Test
  void unknownCodeFallsBackToStatus() {
    Support.Harness h = Support.client(0);
    h.http()
        .json(
            404,
            "{\"error\":{\"code\":\"brand_new\",\"message\":\"x\",\"request_id\":\"r\"}}",
            null);
    ApiException a = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertInstanceOf(NotFoundException.class, a);
    assertEquals("brand_new", a.getCode());
    h.http()
        .json(
            418, "{\"error\":{\"code\":\"teapot\",\"message\":\"x\",\"request_id\":\"r\"}}", null);
    ApiException b = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertEquals(ApiException.class, b.getClass());
    h.http().raw(500, "oops".getBytes(), Map.of("X-Request-ID", "req_h"), false);
    ApiException c = assertThrows(ApiException.class, () -> h.client().balance().get());
    assertInstanceOf(InternalException.class, c);
    assertEquals("req_h", c.getRequestId());
    assertEquals("unknown", c.getCode());
  }

  @Test
  void helpersOnSpecificErrors() {
    Support.Harness h = Support.client(0);
    h.http()
        .json(
            403,
            "{\"error\":{\"code\":\"permission_error\",\"message\":\"x\",\"request_id\":\"r\",\"details\":{\"code\":\"ip_not_allowed\",\"ip\":\"2a02::1\"}}}",
            null);
    PermissionException p =
        assertThrows(PermissionException.class, () -> h.client().balance().get());
    assertTrue(p.isIpNotAllowed());
    assertEquals("2a02::1", p.getObservedIp());
    h.http()
        .json(
            402,
            "{\"error\":{\"code\":\"insufficient_funds\",\"message\":\"x\",\"request_id\":\"r\",\"details\":{\"available\":10,\"requested\":20}}}",
            null);
    InsufficientFundsException f =
        assertThrows(InsufficientFundsException.class, () -> h.client().balance().get());
    assertEquals(10L, f.getAvailable());
    assertEquals(20L, f.getRequested());
  }
}
