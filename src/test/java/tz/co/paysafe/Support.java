package tz.co.paysafe;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Flow;
import javax.net.ssl.SSLSession;

/** Test helpers: fixtures, a scripted HttpTransport and a recording sleeper. */
public final class Support {
  public static final String TEST_KEY = "paysafe_test_9f2Kx7Qm3Rt8Vw2Yz5Ab1Cd4Ef6Gh9Jk";
  public static final String REQUEST_ID = "req_01J7A9Q0K3M4N5P6R7S8T9V0W1";

  private Support() {}

  public static JsonNode fixture(String name) {
    try {
      return Json.mapper()
          .readTree(Files.readAllBytes(Path.of("tests", "fixtures", name + ".json")));
    } catch (IOException e) {
      throw new IllegalStateException("fixture " + name, e);
    }
  }

  /** The first 2xx response of an operation fixture: [code, body node, headers node]. */
  public static Object[] successOf(JsonNode fixture) {
    var it = fixture.get("responses").fields();
    while (it.hasNext()) {
      var e = it.next();
      if (e.getKey().startsWith("2")) {
        return new Object[] {
          Integer.parseInt(e.getKey()), e.getValue().get("body"), e.getValue().get("headers")
        };
      }
    }
    throw new IllegalStateException("no success response");
  }

  public static byte[] bytes(JsonNode node) {
    if (node == null || node.isNull()) {
      return new byte[0];
    }
    return node.toString().getBytes(StandardCharsets.UTF_8);
  }

  public static Map<String, String> headerMap(JsonNode node) {
    Map<String, String> h = new HashMap<>();
    if (node != null) {
      node.fields().forEachRemaining(e -> h.put(e.getKey(), e.getValue().asText()));
    }
    return h;
  }

  /** A scripted transport: queue responses or exceptions, then inspect the recorded requests. */
  public static final class FakeTransport implements HttpTransport {
    private final Deque<Object> queue = new ArrayDeque<>();
    public final List<HttpRequest> requests = new ArrayList<>();
    public final List<byte[]> bodies = new ArrayList<>();

    @Override
    public HttpResponse<byte[]> send(HttpRequest request) throws IOException, InterruptedException {
      requests.add(request);
      bodies.add(request.bodyPublisher().map(Support::drain).orElse(new byte[0]));
      if (queue.isEmpty()) {
        throw new IllegalStateException(
            "No queued response for " + request.method() + " " + request.uri());
      }
      Object next = queue.poll();
      if (next instanceof IOException e) {
        throw e;
      }
      if (next instanceof RuntimeException e) {
        throw e;
      }
      @SuppressWarnings("unchecked")
      HttpResponse<byte[]> r = (HttpResponse<byte[]>) next;
      return r;
    }

    public FakeTransport json(int status, JsonNode body, Map<String, String> headers) {
      return raw(status, bytes(body), headers, true);
    }

    public FakeTransport json(int status, String body, Map<String, String> headers) {
      return raw(status, body.getBytes(StandardCharsets.UTF_8), headers, true);
    }

    public FakeTransport raw(
        int status, byte[] body, Map<String, String> headers, boolean jsonContentType) {
      Map<String, List<String>> h = new HashMap<>();
      if (headers != null) {
        headers.forEach((k, v) -> h.put(k.toLowerCase(), List.of(v)));
      }
      h.putIfAbsent("x-request-id", List.of(REQUEST_ID));
      if (jsonContentType && body.length > 0) {
        h.putIfAbsent("content-type", List.of("application/json"));
      }
      queue.add(new FakeResponse(status, HttpHeaders.of(h, (a, b) -> true), body));
      return this;
    }

    public FakeTransport error(Exception e) {
      queue.add(e);
      return this;
    }

    public FakeTransport timeout() {
      queue.add(new HttpTimeoutException("request timed out"));
      return this;
    }

    public HttpRequest last() {
      return requests.get(requests.size() - 1);
    }

    public byte[] lastBody() {
      return bodies.get(bodies.size() - 1);
    }

    public String lastHeader(String name) {
      return last().headers().firstValue(name).orElse(null);
    }

    public int pending() {
      return queue.size();
    }
  }

  private static byte[] drain(HttpRequest.BodyPublisher publisher) {
    List<Byte> out = new ArrayList<>();
    var done = new java.util.concurrent.CompletableFuture<Void>();
    publisher.subscribe(
        new Flow.Subscriber<>() {
          @Override
          public void onSubscribe(Flow.Subscription s) {
            s.request(Long.MAX_VALUE);
          }

          @Override
          public void onNext(java.nio.ByteBuffer item) {
            while (item.hasRemaining()) {
              out.add(item.get());
            }
          }

          @Override
          public void onError(Throwable t) {
            done.completeExceptionally(t);
          }

          @Override
          public void onComplete() {
            done.complete(null);
          }
        });
    done.join();
    byte[] b = new byte[out.size()];
    for (int i = 0; i < b.length; i++) {
      b[i] = out.get(i);
    }
    return b;
  }

  private record FakeResponse(int statusCode, HttpHeaders headers, byte[] body)
      implements HttpResponse<byte[]> {
    @Override
    public HttpRequest request() {
      return null;
    }

    @Override
    public Optional<HttpResponse<byte[]>> previousResponse() {
      return Optional.empty();
    }

    @Override
    public Optional<SSLSession> sslSession() {
      return Optional.empty();
    }

    @Override
    public URI uri() {
      return null;
    }

    @Override
    public HttpClient.Version version() {
      return HttpClient.Version.HTTP_1_1;
    }
  }

  public static final class Sleeps implements PaySafe.Sleeper {
    public final List<Duration> durations = new ArrayList<>();

    @Override
    public void sleep(Duration duration) {
      durations.add(duration);
    }

    public Duration total() {
      return durations.stream().reduce(Duration.ZERO, Duration::plus);
    }
  }

  public record Harness(PaySafe client, FakeTransport http, Sleeps sleeps) {}

  public static Harness client(int maxRetries) {
    FakeTransport http = new FakeTransport();
    Sleeps sleeps = new Sleeps();
    PaySafe client =
        PaySafe.builder()
            .apiKey(TEST_KEY)
            .baseUrl("https://api.test.invalid")
            .maxRetries(maxRetries)
            .transport(http)
            .sleeper(sleeps)
            .random(() -> 0.5)
            .build();
    return new Harness(client, http, sleeps);
  }

  public static Harness client() {
    return client(4);
  }
}
