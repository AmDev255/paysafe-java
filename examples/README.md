# Examples

The runnable examples live in `src/test/java/examples` so Maven compiles them with the test suite (they are not shipped in the jar). After `mvn -q test-compile`, run one with the test classpath:

```bash
CP="target/classes:target/test-classes:$(mvn -q dependency:build-classpath -Dmdep.outputFile=/dev/stdout)"
PAYSAFE_SECRET_KEY=paysafe_test_... java -cp "$CP" examples.Auth
java -cp "$CP" examples.CreatePayment +255712340000
java -cp "$CP" examples.VerifyWebhook        # self-test against the shared vector
```

| Class | What it does |
|---|---|
| `Auth` | Reads the key, calls the balance, prints the rate-limit budget |
| `CreatePayment` | Creates a payment with a persisted idempotency key and polls to a terminal state |
| `GetPayment` | Retrieves a payment and waits for it to finish |
| `ListPayments` | Lists succeeded payments across pages |
| `RefundPayment` | Refunds a payment and waits for the result |
| `PaymentLinkExample` | Creates, lists, pauses and archives a payment link |
| `ControlNumberExample` | Issues a control number with instalments, reads entries, cancels it |
| `TransferExample` | Sends a transfer and lists recent ones |
| `WebhookEndpointsExample` | Registers, updates and deletes a webhook endpoint |
| `EventsExample` | Lists events and their delivery attempts |
| `CustomersAndBalance` | Balance, ledger entries and customers |
| `VerifyWebhook` | A webhook receiver on the JDK HTTP server, with deduplication |

`webhooks/SpringBootWebhookController.java` shows the same verification inside a Spring Boot controller.
