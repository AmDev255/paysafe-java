package tz.co.paysafe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import tz.co.paysafe.errors.SignatureVerificationException;
import tz.co.paysafe.models.Event;

/**
 * Webhook signature verification: HMAC-SHA256 over "timestamp.rawBody", constant-time comparison.
 */
public final class Webhooks {
  public static final String SIGNATURE_HEADER = "PaySafe-Signature";
  public static final int DEFAULT_TOLERANCE_SECONDS = 300;
  private static final int MAX_HEADER_BYTES = 4096;
  private static final int MAX_PAYLOAD_BYTES = 1024 * 1024;

  private Webhooks() {}

  /** Builds a PaySafe-Signature value. Intended for tests. */
  public static String sign(String secret, byte[] payload, long timestamp) {
    return "t=" + timestamp + ",v1=" + hmacHex(secret, timestamp, payload);
  }

  /**
   * True when the raw payload was signed by the secret within the tolerance window. Never throws.
   */
  public static boolean verifySignature(String secret, byte[] payload, String header) {
    return verifySignature(List.of(secret), payload, header, DEFAULT_TOLERANCE_SECONDS, null);
  }

  /**
   * @param secrets one or more candidate secrets (several during a rotation on your side)
   * @param tolerance seconds the delivery timestamp may differ from now
   * @param now Unix seconds to compare against, or null for the current time
   */
  public static boolean verifySignature(
      List<String> secrets, byte[] payload, String header, int tolerance, Long now) {
    try {
      check(secrets, payload, header, tolerance, now);
      return true;
    } catch (SignatureVerificationException e) {
      return false;
    }
  }

  /** Verifies the delivery and returns the typed event. */
  public static Event constructEvent(String secret, byte[] payload, String header) {
    return constructEvent(List.of(secret), payload, header, DEFAULT_TOLERANCE_SECONDS, null);
  }

  public static Event constructEvent(
      List<String> secrets, byte[] payload, String header, int tolerance, Long now) {
    check(secrets, payload, header, tolerance, now);
    Event event;
    try {
      event = Json.decode(payload, Event.class);
    } catch (IOException e) {
      throw new SignatureVerificationException(
          SignatureVerificationException.INVALID_PAYLOAD, "Webhook payload is not an event object");
    }
    if (event == null || event.id() == null || event.type() == null) {
      throw new SignatureVerificationException(
          SignatureVerificationException.INVALID_PAYLOAD, "Webhook payload is not an event object");
    }
    return event;
  }

  private static void check(
      List<String> secrets, byte[] payload, String header, int tolerance, Long now) {
    if (header == null || header.trim().isEmpty()) {
      throw new SignatureVerificationException(
          SignatureVerificationException.MISSING_HEADER, "PaySafe-Signature header is missing");
    }
    if (header.length() > MAX_HEADER_BYTES || payload.length > MAX_PAYLOAD_BYTES) {
      throw new SignatureVerificationException(
          SignatureVerificationException.MALFORMED_HEADER,
          "Webhook header or payload is too large");
    }
    String timestamp = null;
    List<String> signatures = new ArrayList<>();
    for (String part : header.split(",")) {
      int eq = part.indexOf('=');
      if (eq < 0) {
        continue;
      }
      String key = part.substring(0, eq).trim();
      String value = part.substring(eq + 1).trim();
      if (key.equals("t")) {
        timestamp = value;
      } else if (key.equals("v1")) {
        signatures.add(value.toLowerCase(Locale.ROOT));
      }
    }
    if (timestamp == null || !timestamp.matches("\\d+") || signatures.isEmpty()) {
      throw new SignatureVerificationException(
          SignatureVerificationException.MALFORMED_HEADER, "PaySafe-Signature header is malformed");
    }
    long t = Long.parseLong(timestamp);
    long current = now != null ? now : System.currentTimeMillis() / 1000;
    if (Math.abs(current - t) > tolerance) {
      throw new SignatureVerificationException(
          SignatureVerificationException.TIMESTAMP_OUTSIDE_TOLERANCE,
          "Webhook timestamp is outside the tolerance window");
    }
    for (String secret : secrets) {
      byte[] expected = hmacHex(secret, t, payload).getBytes(StandardCharsets.US_ASCII);
      for (String signature : signatures) {
        if (MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.US_ASCII))) {
          return;
        }
      }
    }
    throw new SignatureVerificationException(
        SignatureVerificationException.SIGNATURE_MISMATCH, "Webhook signature does not match");
  }

  private static String hmacHex(String secret, long timestamp, byte[] payload) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
      mac.update(payload);
      byte[] digest = mac.doFinal();
      StringBuilder hex = new StringBuilder(digest.length * 2);
      for (byte b : digest) {
        hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
      }
      return hex.toString();
    } catch (NoSuchAlgorithmException | InvalidKeyException e) {
      throw new IllegalStateException("HmacSHA256 unavailable", e);
    }
  }
}
