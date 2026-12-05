# PaySafe Java SDK

Official Java library for the [PaySafe](https://paysafe.co.tz) payments API. Accept mobile-money payments in Tanzania, issue refunds, control numbers and payment links, move money between projects, and receive signed webhooks.

Part of the [PaySafe SDK directory](https://github.com/AmDev255/paysafe-sdks). API reference: https://paysafe.co.tz/docs.

## Features

- Every served PaySafe API operation (29 operations, 10 resources) with typed request and response models
- Sandbox and production selected automatically from the key prefix
- Safe retries that honour `Retry-After`, idempotency keys that survive retries, cursor pagination helpers
- Polling helpers that wait for a payment, refund or transfer to reach a terminal state
- Webhook signature verification with secret rotation support and constant-time comparison
- One structured exception per documented error code, every error carries the request id
- Configurable timeouts, base URL, logger and HTTP client

## Installation

```xml
<dependency>
  <groupId>tz.co.paysafe</groupId>
  <artifactId>paysafe-java</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Requirements

JDK 17 or newer. Uses `java.net.http.HttpClient` and Jackson for JSON.

## Authentication

Create a secret key in the dashboard under API keys. Test keys start with `paysafe_test_`, live keys with `paysafe_live_`. Keep keys on the server; never ship them in browsers or mobile apps. The SDK reads `PAYSAFE_SECRET_KEY` when no key is passed.

## Sandbox setup

Use a `paysafe_test_` key. The sandbox is the same API with a simulated provider; the last four digits of the customer phone choose the outcome (`0000` succeeds, `1111` is declined, `4444` expires, see the [Sandbox guide](https://paysafe.co.tz/docs/sandbox)).

## Production setup

Switch to a `paysafe_live_` key once your organisation is verified. Register a live webhook endpoint and add your server's address to the project's IP allowlist. Nothing else changes.

## Quickstart

```java
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.models.Payment;
import tz.co.paysafe.params.CreatePaymentParams;

PaySafe client = PaySafe.builder().apiKey(System.getenv("PAYSAFE_SECRET_KEY")).build(); // paysafe_test_… selects the sandbox

Payment payment = client.payments().create(
    CreatePaymentParams.of(10000, "+255712340000")                // TZS, integer
        .customer(new CreatePaymentParams.CustomerParams().phone("+255712340000").name("Amina Juma"))
        .reference("order-8812"),
    RequestOptions.idempotencyKey("order-8812-attempt-1"));       // persist the key before calling
System.out.println(payment.id() + " " + payment.status());        // 202 Accepted: still pending

Payment done = client.payments().waitForTerminal(payment.id()); // or wait for the webhook
if (done.isSuccessful()) {
  System.out.println("Paid, net TZS " + done.net());
}
```

## Supported API resources

| Resource | Operations |
|---|---|
| Payments | create, list, get, cancel, waitForTerminal |
| Payment links | create, list, get, update |
| Control numbers | create, list, get, cancel |
| Refunds | create, list, get, waitForTerminal |
| Top-ups | create, list, get |
| Balance | get, transactions |
| Customers | list, get |
| Transfers | create, list, get, waitForTerminal |
| Webhook endpoints | list, create, get, update, delete |
| Events | list, get |
| Webhooks | verifySignature, constructEvent |

Planned by PaySafe and not yet served (not included): `ping`, payouts (`createPayout`, `getPayout`), `rotateWebhookEndpointSecret`.

## Usage examples

Runnable programs live in `src/test/java/examples` (see [`examples/README.md`](examples/README.md)): authentication, creating and polling a payment, listing with pagination, refunds, payment links, control numbers, transfers, webhook endpoints, events, customers and balance, and a webhook receiver, plus a Spring Boot controller under `examples/webhooks/`.

Every resource follows the same shape: `create`, `list`, `get`, plus resource-specific actions, each with an overload taking `RequestOptions`. Lists return a `Page<T>` with `getData()`, `hasMore()`, `getNextCursor()`, `nextPage()` and `autoPagingIterable()`.

```java
// Pagination
for (Payment p : client.payments().list(new ListPaymentsParams().status("succeeded").limit(100)).autoPagingIterable()) { }

// Top-ups: add money to your own balance (prompt(false) opens the order for token, QR or hosted-page payment)
Topup topup = client.topups().create(CreateTopupParams.of(500_000, "+255712345000").prompt(false).reference("FLOAT-DEC-03"));
topup = client.topups().get(topup.id()); // topup.checkout() holds payToken(), qr() and url() once the order is open

// Refunds
Refund refund = client.refunds().create(CreateRefundParams.of(payment.id()).amount(5000).reason("requested_by_customer"));

// Payment links and control numbers
PaymentLink link = client.paymentLinks().create(new CreatePaymentLinkParams().title("Workshop ticket").amount(25000));
ControlNumber number = client.controlNumbers().create(new CreateControlNumberParams().payerName("Amina Juma").title("Term 2 fees").amount(450000));

// Transfers, balance, customers, events
Transfer transfer = client.transfers().create(CreateTransferParams.of("merchant_shop", 5000));
BalanceObject balance = client.balance().get();
Customer customer = client.customers().get("cus_…");
Event event = client.events().get("evt_…");

// Webhook endpoints (the secret is returned once)
WebhookEndpoint endpoint = client.webhookEndpoints().create(WebhookEndpointParams.of("https://example.com/paysafe").events(List.of("payment.succeeded")));
```

Models are Java records mirroring the API JSON (snake_case mapped to camelCase accessors); nullable fields are null. Every returned object carries `lastResponse()` with `status()`, `requestId()`, `rateLimit()`, `idempotentReplayed()` and the `idempotencyKey()` that was sent. `RequestOptions.builder()` sets `idempotencyKey`, `requestId`, `timeout`, `maxRetries` and extra headers. The client is immutable and thread-safe; it uses `java.net.http.HttpClient` by default and accepts your own via `httpClient(...)`.

Retries: 429 and 503 wait for `Retry-After`; `idempotency_in_progress` waits one second; 5xx and network errors are retried only when the request is idempotent (GET, PATCH, DELETE, or a POST with an idempotency key). The SDK generates a UUID key for `payments().create`, `refunds().create`, `transfers().create` and `payments().cancel` when you do not pass one; pass your own key derived from the order to survive process restarts.

Security: ids, filters, headers and amounts are validated before any request; path and query values are percent-encoded; the base URL must be https (plain http only for localhost or `allowInsecureHttp(true)`); redirects are never followed; response bodies are capped at 16 MB; the key never appears in exceptions or logs.

## Error handling

Every non-2xx response throws a subclass of `ApiException` (unchecked) chosen by the error code, with `getStatus()`, `getCode()`, `getMessage()`, `getRequestId()`, `getParam()`, `getDetails()`, `getDocUrl()`, `getRetryAfter()` and `getRateLimit()`:

```java
try {
  client.payments().cancel(id);
} catch (ValidationException e) {        // 400: fix the request (e.getParam() names the field)
} catch (InvalidStateException e) {      // 409: read the object and decide again
} catch (RateLimitException e) {         // 429 after retries: back off e.getRetryAfter() seconds
} catch (ApiException e) {               // anything else from the API; e.toString() is "code (status) message [request_id]"
} catch (ApiConnectionException e) {     // no response at all (DNS, TLS, timeout: ApiTimeoutException)
} catch (InvalidRequestException e) {    // rejected locally before any request was sent
}
```

Classes in `tz.co.paysafe.errors`: ValidationException, AuthenticationException, PermissionException (`isIpNotAllowed()`, `getObservedIp()`), FeatureDisabledException, NotFoundException, InsufficientFundsException (`getAvailable()`, `getRequested()`), ConflictException, IdempotencyConflictException, IdempotencyInProgressException, InvalidStateException, RateLimitException (`getScope()`), ProviderException, ProviderUnavailableException, ServiceUnavailableException, InternalException, ApiConnectionException, ApiTimeoutException, ResponseTooLargeException, SignatureVerificationException, PollingTimeoutException, ConfigurationException, InvalidRequestException. Unknown codes map by HTTP status.

## Webhook integration

Verify the raw body before parsing it. `Webhooks.constructEvent` checks the `PaySafe-Signature` header (HMAC-SHA256 over `t.body`, 300 s tolerance, constant-time comparison, several `v1=` values during rotation) and returns a typed `Event`:

```java
byte[] rawBody = request.getInputStream().readAllBytes(); // exact bytes, never re-serialised JSON
try {
  Event event = Webhooks.constructEvent(System.getenv("PAYSAFE_WEBHOOK_SECRET"), rawBody, request.getHeader("PaySafe-Signature"));
  if ("payment.succeeded".equals(event.type())) {
    event.payment().ifPresent(p -> markPaid(p.reference())); // deduplicate on event.id() first
  }
} catch (SignatureVerificationException e) {
  response.setStatus(400);
}
```

`Webhooks.verifySignature` returns a boolean instead of throwing; the `List<String>` overloads accept several secrets and a custom tolerance. `examples/webhooks/SpringBootWebhookController.java` shows a Spring Boot controller and `examples.VerifyWebhook` a complete receiver on the JDK server.

## Testing

```bash
mvn -B verify          # spotless check, compile with -Werror, unit + contract + network + security + webhook tests, jar
```

Tests run offline against the fixtures in `tests/fixtures/` that are shared by every PaySafe SDK (HTTP is faked through the `HttpTransport` interface). The integration tests run only when `PAYSAFE_SECRET_KEY` holds a `paysafe_test_` key (and optionally `PAYSAFE_BASE_URL`); they refuse live keys and use the sandbox phone suffixes documented at https://paysafe.co.tz/docs/sandbox. Examples are compiled with the tests; see `examples/README.md` for how to run them.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Report security issues as described in [SECURITY.md](SECURITY.md).

## License

[MIT](LICENSE)
