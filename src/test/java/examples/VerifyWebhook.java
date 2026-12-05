package examples;

import com.fasterxml.jackson.databind.JsonNode;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import tz.co.paysafe.Json;
import tz.co.paysafe.Webhooks;
import tz.co.paysafe.errors.SignatureVerificationException;
import tz.co.paysafe.models.Event;

/**
 * Minimal webhook receiver on the JDK HTTP server. Verifies the signature before anything else.
 * Without PAYSAFE_WEBHOOK_SECRET it checks itself against the shared test vector and exits.
 */
public final class VerifyWebhook {
  public static void main(String[] args) throws IOException {
    String secret = System.getenv("PAYSAFE_WEBHOOK_SECRET");
    if (secret == null || secret.isEmpty()) {
      JsonNode v =
          Json.mapper()
              .readTree(Files.readAllBytes(Path.of("tests", "fixtures", "webhook-vector.json")));
      Event event =
          Webhooks.constructEvent(
              List.of(v.get("secret").asText()),
              v.get("body").asText().getBytes(StandardCharsets.UTF_8),
              v.get("header").asText(),
              300,
              v.get("nowValid").asLong());
      System.out.println(
          "Self-test ok: " + event.type() + " " + event.payment().orElseThrow().id());
      return;
    }
    Set<String> seen = Collections.synchronizedSet(new HashSet<>());
    HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
    server.createContext(
        "/paysafe/webhook",
        exchange -> {
          byte[] rawBody;
          try (InputStream in = exchange.getRequestBody()) {
            rawBody = in.readNBytes(1 << 20);
          }
          String response;
          int status;
          try {
            Event event =
                Webhooks.constructEvent(
                    secret,
                    rawBody,
                    exchange.getRequestHeaders().getFirst(Webhooks.SIGNATURE_HEADER));
            if (!seen.add(event.id())) {
              response = "duplicate";
            } else {
              switch (event.type()) {
                case "payment.succeeded" ->
                    event
                        .payment()
                        .ifPresent(p -> System.out.println("paid " + p.id() + " " + p.amount()));
                case "payment.failed", "payment.expired" ->
                    System.out.println("not paid: " + event.type());
                default -> System.out.println("ignored " + event.type());
              }
              response = "ok";
            }
            status = 200;
          } catch (SignatureVerificationException e) {
            response = "invalid signature: " + e.getReason();
            status = 400;
          }
          byte[] out = response.getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(status, out.length);
          try (OutputStream os = exchange.getResponseBody()) {
            os.write(out);
          }
        });
    System.out.println("Listening on http://localhost:8080");
    server.start();
  }
}
