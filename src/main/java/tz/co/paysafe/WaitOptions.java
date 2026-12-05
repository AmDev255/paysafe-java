package tz.co.paysafe;

import java.time.Duration;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Options for the waitForTerminal helpers. */
public final class WaitOptions {
  Duration interval;
  Duration timeout;
  Consumer<String> onUpdate;
  BooleanSupplier shouldStop;

  public static WaitOptions defaults() {
    return new WaitOptions();
  }

  /** Time between polls (minimum 500 ms). */
  public WaitOptions interval(Duration interval) {
    this.interval = interval;
    return this;
  }

  /** Give up after this much waiting. */
  public WaitOptions timeout(Duration timeout) {
    this.timeout = timeout;
    return this;
  }

  /** Called with the status whenever it changes. */
  public WaitOptions onUpdate(Consumer<String> onUpdate) {
    this.onUpdate = onUpdate;
    return this;
  }

  /** Return true to stop early. */
  public WaitOptions shouldStop(BooleanSupplier shouldStop) {
    this.shouldStop = shouldStop;
    return this;
  }
}
