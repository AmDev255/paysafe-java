// Spring Boot controller for PaySafe webhooks. Reviewed, not compiled in this repository (Spring is not a dependency).
// application.properties: paysafe.webhook-secret=${PAYSAFE_WEBHOOK_SECRET}
package com.example.payments;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tz.co.paysafe.Webhooks;
import tz.co.paysafe.errors.SignatureVerificationException;
import tz.co.paysafe.models.Event;

@RestController
public class SpringBootWebhookController {
  private final String secret;

  public SpringBootWebhookController(@Value("${paysafe.webhook-secret}") String secret) {
    this.secret = secret;
  }

  // byte[] keeps the exact bytes PaySafe signed; a parsed object would break verification.
  @PostMapping(path = "/paysafe/webhook", consumes = "application/json")
  public ResponseEntity<String> handle(@RequestBody byte[] rawBody, @RequestHeader(value = "PaySafe-Signature", required = false) String signature) {
    Event event;
    try {
      event = Webhooks.constructEvent(secret, rawBody, signature);
    } catch (SignatureVerificationException e) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("invalid signature");
    }
    // Persist event.id() first and skip duplicates; deliveries can repeat and arrive out of order.
    if ("payment.succeeded".equals(event.type())) {
      event.payment().ifPresent(p -> {
        // Mark the order identified by p.reference() as paid.
      });
    }
    return ResponseEntity.ok("ok");
  }
}
