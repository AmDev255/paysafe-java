package tz.co.paysafe;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import tz.co.paysafe.errors.ApiConnectionException;
import tz.co.paysafe.errors.ApiException;
import tz.co.paysafe.errors.ApiTimeoutException;
import tz.co.paysafe.errors.ConfigurationException;
import tz.co.paysafe.errors.ErrorMapper;
import tz.co.paysafe.errors.ResponseTooLargeException;
import tz.co.paysafe.resources.Balance;
import tz.co.paysafe.resources.ControlNumbers;
import tz.co.paysafe.resources.Customers;
import tz.co.paysafe.resources.Events;
import tz.co.paysafe.resources.PaymentLinks;
import tz.co.paysafe.resources.Payments;
import tz.co.paysafe.resources.Refunds;
import tz.co.paysafe.resources.Topups;
import tz.co.paysafe.resources.Transfers;
import tz.co.paysafe.resources.WebhookEndpoints;

/**
 * Client for one PaySafe project in one environment. Thread-safe; build with {@link #builder()}.
 */
public final class PaySafe {
  public static final String VERSION = "0.1.0";
  public static final String DEFAULT_BASE_URL = "https://api.paysafe.co.tz";
  public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(30);
  public static final int DEFAULT_MAX_RETRIES = 4;
  public static final int MAX_RESPONSE_BYTES = 16 * 1024 * 1024;

  private static final Duration INITIAL_BACKOFF = Duration.ofMillis(500);
  private static final Duration MAX_BACKOFF = Duration.ofSeconds(8);
  private static final Duration IN_PROGRESS_SLEEP = Duration.ofSeconds(1);

  /** Pauses between attempts; tests inject a no-op. */
  @FunctionalInterface
  public interface Sleeper {
    void sleep(Duration duration) throws InterruptedException;
  }

  private final String apiKey;
  private final String baseUrl;
  private final Duration timeout;
  private final int maxRetries;
  private final String apiVersion;
  private final String userAgent;
  private final HttpTransport transport;
  private final Consumer<LogRecord> logger;
  private final Sleeper sleeper;
  private final DoubleSupplier random;
  private final Environment environment;

  private final Payments payments;
  private final PaymentLinks paymentLinks;
  private final ControlNumbers controlNumbers;
  private final Refunds refunds;
  private final Topups topups;
  private final Balance balance;
  private final Customers customers;
  private final Transfers transfers;
  private final WebhookEndpoints webhookEndpoints;
  private final Events events;

  private PaySafe(Builder b) {
    String key = b.apiKey != null ? b.apiKey : System.getenv("PAYSAFE_SECRET_KEY");
    if (key == null || key.isEmpty()) {
      throw new ConfigurationException("No API key given and PAYSAFE_SECRET_KEY is not set");
    }
    if (!key.matches("[A-Za-z0-9_]+")) {
      throw new ConfigurationException("API key contains invalid characters");
    }
    this.environment = Environment.fromApiKey(key);
    this.apiKey = key;

    String url = b.baseUrl != null ? b.baseUrl : System.getenv("PAYSAFE_BASE_URL");
    if (url == null || url.isEmpty()) {
      url = DEFAULT_BASE_URL;
    }
    if (url.chars().anyMatch(Character::isWhitespace) || Validate.hasControl(url, false)) {
      throw new ConfigurationException("baseUrl contains whitespace or control characters");
    }
    while (url.endsWith("/")) {
      url = url.substring(0, url.length() - 1);
    }
    if (url.endsWith("/v1")) {
      url = url.substring(0, url.length() - 3);
    }
    URI parsed;
    try {
      parsed = new URI(url);
    } catch (URISyntaxException e) {
      throw new ConfigurationException("baseUrl must be an absolute URL");
    }
    if (parsed.getScheme() == null
        || parsed.getHost() == null
        || parsed.getUserInfo() != null
        || parsed.getQuery() != null
        || parsed.getFragment() != null) {
      throw new ConfigurationException(
          "baseUrl must be an absolute URL without credentials, query or fragment");
    }
    String scheme = parsed.getScheme().toLowerCase(Locale.ROOT);
    if (!scheme.equals("https")
        && !(scheme.equals("http")
            && (b.allowInsecureHttp || Validate.isLoopback(parsed.getHost())))) {
      throw new ConfigurationException(
          "baseUrl must use https (plain http is only allowed for localhost or with allowInsecureHttp)");
    }
    this.baseUrl = url;
    if (b.timeout.isZero() || b.timeout.isNegative()) {
      throw new ConfigurationException("timeout must be positive");
    }
    if (b.maxRetries < 0) {
      throw new ConfigurationException("maxRetries must be zero or more");
    }
    if (b.userAgentSuffix != null && Validate.hasControl(b.userAgentSuffix, false)) {
      throw new ConfigurationException("userAgentSuffix contains control characters");
    }
    this.timeout = b.timeout;
    this.maxRetries = b.maxRetries;
    this.apiVersion = b.apiVersion;
    this.userAgent =
        "paysafe-java/"
            + VERSION
            + " (Java "
            + System.getProperty("java.version")
            + ")"
            + (b.userAgentSuffix != null ? " " + b.userAgentSuffix : "");
    this.transport =
        b.transport != null
            ? b.transport
            : HttpTransport.of(
                HttpClient.newBuilder()
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build());
    this.logger = b.logger;
    this.sleeper = b.sleeper != null ? b.sleeper : d -> Thread.sleep(d.toMillis());
    this.random = b.random != null ? b.random : () -> ThreadLocalRandom.current().nextDouble();

    this.payments = new Payments(this);
    this.paymentLinks = new PaymentLinks(this);
    this.controlNumbers = new ControlNumbers(this);
    this.refunds = new Refunds(this);
    this.topups = new Topups(this);
    this.balance = new Balance(this);
    this.customers = new Customers(this);
    this.transfers = new Transfers(this);
    this.webhookEndpoints = new WebhookEndpoints(this);
    this.events = new Events(this);
  }

  public static Builder builder() {
    return new Builder();
  }

  /** A client with the key from PAYSAFE_SECRET_KEY and default options. */
  public static PaySafe fromEnvironment() {
    return builder().build();
  }

  public Environment environment() {
    return environment;
  }

  public Payments payments() {
    return payments;
  }

  public PaymentLinks paymentLinks() {
    return paymentLinks;
  }

  public ControlNumbers controlNumbers() {
    return controlNumbers;
  }

  public Refunds refunds() {
    return refunds;
  }

  public Topups topups() {
    return topups;
  }

  public Balance balance() {
    return balance;
  }

  public Customers customers() {
    return customers;
  }

  public Transfers transfers() {
    return transfers;
  }

  public WebhookEndpoints webhookEndpoints() {
    return webhookEndpoints;
  }

  public Events events() {
    return events;
  }

  /** Low-level escape hatch: any method and path under /v1 with the decoded response. */
  public ApiResponse request(
      String method, String path, Map<String, String> query, Object body, RequestOptions options) {
    return send(
        method.toUpperCase(Locale.ROOT), "/" + path.replaceFirst("^/+", ""), query, body, options);
  }

  /** Sleeper used by the polling helpers. */
  public void pause(Duration duration) throws InterruptedException {
    sleeper.sleep(duration);
  }

  public ApiResponse send(
      String method, String path, Map<String, String> query, Object body, RequestOptions options) {
    RequestOptions opts = RequestOptions.orDefault(options);
    StringBuilder target = new StringBuilder(baseUrl).append(path);
    if (query != null && !query.isEmpty()) {
      StringBuilder qs = new StringBuilder();
      for (Map.Entry<String, String> e : query.entrySet()) {
        if (e.getValue() == null) {
          continue;
        }
        Validate.queryValue(e.getKey(), e.getValue());
        qs.append(qs.length() == 0 ? '?' : '&')
            .append(encode(e.getKey()))
            .append('=')
            .append(encode(e.getValue()));
      }
      target.append(qs);
    }
    byte[] encoded = body == null ? null : Json.encodeBytes(body);
    if (encoded != null) {
      Validate.bodySize(encoded);
    }
    boolean retryable =
        method.equals("GET")
            || method.equals("DELETE")
            || method.equals("PATCH")
            || opts.getIdempotencyKey() != null;
    int maxAttempts = 1 + (opts.getMaxRetries() != null ? opts.getMaxRetries() : maxRetries);
    Duration perAttempt = opts.getTimeout() != null ? opts.getTimeout() : timeout;

    for (int attempt = 1; ; attempt++) {
      long started = System.nanoTime();
      ApiResponse response;
      try {
        response = sendOnce(method, target.toString(), encoded, opts, perAttempt);
      } catch (ApiConnectionException e) {
        log(method, path, null, attempt, started, null, e.getMessage());
        if (!retryable || attempt >= maxAttempts || e instanceof ResponseTooLargeException) {
          throw e;
        }
        pauseQuietly(backoff(attempt));
        continue;
      }
      log(method, path, response.status(), attempt, started, response.requestId(), null);
      if (response.status() < 300) {
        return response;
      }
      if (response.status() < 400) {
        throw new ApiException(
            response.status(),
            "unexpected_redirect",
            "The API answered with a redirect, which this SDK never follows",
            response.requestId(),
            null,
            null,
            null,
            response.headers(),
            null,
            response.rateLimit());
      }
      ApiException error = ErrorMapper.fromResponse(response);
      Duration delay = retryDelay(error, retryable, attempt);
      if (delay == null || attempt >= maxAttempts) {
        throw error;
      }
      pauseQuietly(delay);
    }
  }

  private Duration retryDelay(ApiException error, boolean retryable, int attempt) {
    if ("idempotency_in_progress".equals(error.getCode())) {
      return IN_PROGRESS_SLEEP;
    }
    if (error.getStatus() == 429 || error.getStatus() == 503) {
      return error.getRetryAfter() != null
          ? Duration.ofSeconds(error.getRetryAfter())
          : backoff(attempt);
    }
    if (error.getStatus() >= 500 && !"provider_error".equals(error.getCode()) && retryable) {
      return backoff(attempt);
    }
    return null;
  }

  private Duration backoff(int attempt) {
    long ceiling =
        Math.min(MAX_BACKOFF.toMillis(), INITIAL_BACKOFF.toMillis() << Math.min(attempt - 1, 20));
    return Duration.ofMillis((long) (random.getAsDouble() * (ceiling + 1)));
  }

  private void pauseQuietly(Duration d) {
    try {
      sleeper.sleep(d);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ApiConnectionException("Interrupted while waiting to retry", e);
    }
  }

  private ApiResponse sendOnce(
      String method, String target, byte[] body, RequestOptions opts, Duration perAttempt) {
    HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(target)).timeout(perAttempt);
    rb.header("Authorization", "Bearer " + apiKey)
        .header("Accept", "application/json")
        .header("User-Agent", userAgent);
    if (apiVersion != null) {
      rb.header("PaySafe-Version", apiVersion);
    }
    if (opts.getIdempotencyKey() != null) {
      rb.header("Idempotency-Key", opts.getIdempotencyKey());
    }
    if (opts.getRequestId() != null) {
      rb.header("X-Request-ID", opts.getRequestId());
    }
    opts.getHeaders().forEach(rb::header);
    if (body != null) {
      rb.header("Content-Type", "application/json");
      rb.method(method, HttpRequest.BodyPublishers.ofByteArray(body));
    } else {
      rb.method(method, HttpRequest.BodyPublishers.noBody());
    }
    HttpResponse<byte[]> raw;
    try {
      raw = transport.send(rb.build());
    } catch (HttpTimeoutException e) {
      throw new ApiTimeoutException("Request to PaySafe timed out: " + e.getMessage(), e);
    } catch (IOException e) {
      throw new ApiConnectionException("Could not reach PaySafe: " + e.getMessage(), e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ApiConnectionException("Interrupted while calling PaySafe", e);
    }
    long length = raw.headers().firstValueAsLong("content-length").orElse(-1);
    if (length > MAX_RESPONSE_BYTES
        || (raw.body() != null && raw.body().length > MAX_RESPONSE_BYTES)) {
      throw new ResponseTooLargeException();
    }
    Map<String, String> headers = new LinkedHashMap<>();
    raw.headers()
        .map()
        .forEach((k, v) -> headers.put(k.toLowerCase(Locale.ROOT), String.join(", ", v)));
    byte[] bytes = raw.body() == null ? new byte[0] : raw.body();
    return new ApiResponse(
        raw.statusCode(), Collections.unmodifiableMap(headers), bytes, opts.getIdempotencyKey());
  }

  private static String encode(String s) {
    StringBuilder out = new StringBuilder();
    for (byte b : s.getBytes(StandardCharsets.UTF_8)) {
      int c = b & 0xFF;
      if ((c >= 'A' && c <= 'Z')
          || (c >= 'a' && c <= 'z')
          || (c >= '0' && c <= '9')
          || c == '-'
          || c == '_'
          || c == '.'
          || c == '~') {
        out.append((char) c);
      } else {
        out.append('%').append(String.format("%02X", c));
      }
    }
    return out.toString();
  }

  private void log(
      String method,
      String path,
      Integer status,
      int attempt,
      long startedNanos,
      String requestId,
      String error) {
    if (logger != null) {
      logger.accept(
          new LogRecord(
              method,
              path,
              status,
              attempt,
              Duration.ofNanos(System.nanoTime() - startedNanos),
              requestId,
              error));
    }
  }

  public static final class Builder {
    private String apiKey;
    private String baseUrl;
    private Duration timeout = DEFAULT_TIMEOUT;
    private int maxRetries = DEFAULT_MAX_RETRIES;
    private String apiVersion;
    private HttpTransport transport;
    private Consumer<LogRecord> logger;
    private String userAgentSuffix;
    private boolean allowInsecureHttp;
    private Sleeper sleeper;
    private DoubleSupplier random;

    /** Secret key. Defaults to PAYSAFE_SECRET_KEY. */
    public Builder apiKey(String apiKey) {
      this.apiKey = apiKey;
      return this;
    }

    /** Defaults to PAYSAFE_BASE_URL, then https://api.paysafe.co.tz. */
    public Builder baseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
      return this;
    }

    /** Per-attempt timeout (default 30 s). */
    public Builder timeout(Duration timeout) {
      this.timeout = timeout;
      return this;
    }

    /** Retries after the first attempt (default 4, so 5 attempts). */
    public Builder maxRetries(int maxRetries) {
      this.maxRetries = maxRetries;
      return this;
    }

    /** Value for the PaySafe-Version header. */
    public Builder apiVersion(String apiVersion) {
      this.apiVersion = apiVersion;
      return this;
    }

    public Builder httpClient(HttpClient client) {
      this.transport = HttpTransport.of(client);
      return this;
    }

    public Builder transport(HttpTransport transport) {
      this.transport = transport;
      return this;
    }

    /** Receives one record per attempt; never contains the key or bodies. */
    public Builder logger(Consumer<LogRecord> logger) {
      this.logger = logger;
      return this;
    }

    public Builder userAgentSuffix(String suffix) {
      this.userAgentSuffix = suffix;
      return this;
    }

    /** Allow a plain-http base URL for a non-loopback host. */
    public Builder allowInsecureHttp(boolean allow) {
      this.allowInsecureHttp = allow;
      return this;
    }

    /** Test hook: replaces Thread.sleep between attempts and polls. */
    public Builder sleeper(Sleeper sleeper) {
      this.sleeper = sleeper;
      return this;
    }

    /** Test hook: source of jitter. */
    public Builder random(DoubleSupplier random) {
      this.random = random;
      return this;
    }

    public PaySafe build() {
      return new PaySafe(this);
    }
  }
}
