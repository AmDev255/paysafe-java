package tz.co.paysafe;

import java.time.Duration;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import tz.co.paysafe.errors.ApiConnectionException;
import tz.co.paysafe.errors.PollingTimeoutException;

/** Shared polling loop for the waitForTerminal helpers. */
public final class Polling {
  private static final Duration MIN_INTERVAL = Duration.ofMillis(500);
  private static final Duration SLOW_AFTER = Duration.ofSeconds(30);
  private static final Duration SLOW_INTERVAL = Duration.ofSeconds(5);

  private Polling() {}

  public static <T> T poll(
      PaySafe client,
      Supplier<T> fetch,
      Function<T, String> status,
      Predicate<T> terminal,
      Duration defaultInterval,
      Duration defaultTimeout,
      WaitOptions options,
      String what) {
    WaitOptions o = options == null ? WaitOptions.defaults() : options;
    Duration interval = o.interval != null ? o.interval : defaultInterval;
    if (interval.compareTo(MIN_INTERVAL) < 0) {
      interval = MIN_INTERVAL;
    }
    Duration timeout = o.timeout != null ? o.timeout : defaultTimeout;
    Duration waited = Duration.ZERO;
    String last = null;
    boolean first = true;
    while (true) {
      T obj = fetch.get();
      String s = status.apply(obj);
      if (o.onUpdate != null && (first || !Objects.equals(s, last))) {
        o.onUpdate.accept(s);
      }
      first = false;
      last = s;
      if (terminal.test(obj)) {
        return obj;
      }
      if (o.shouldStop != null && o.shouldStop.getAsBoolean()) {
        throw new PollingTimeoutException("Polling for " + what + " was cancelled", obj);
      }
      if (waited.compareTo(timeout) >= 0) {
        throw new PollingTimeoutException(
            what + " did not reach a terminal state within " + timeout, obj);
      }
      Duration delay = interval;
      if (waited.compareTo(SLOW_AFTER) >= 0 && delay.compareTo(SLOW_INTERVAL) < 0) {
        delay = SLOW_INTERVAL;
      }
      Duration remaining = timeout.minus(waited);
      if (delay.compareTo(remaining) > 0) {
        delay = remaining;
      }
      try {
        client.pause(delay);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new ApiConnectionException("Interrupted while polling " + what, e);
      }
      waited = waited.plus(delay);
    }
  }
}
