package examples;

import java.time.Duration;
import java.time.Instant;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.models.Event;
import tz.co.paysafe.params.ListEventsParams;

/** Lists recent payment events and shows the delivery attempts for the newest one. */
public final class EventsExample {
  public static void main(String[] args) {
    PaySafe client = PaySafe.fromEnvironment();
    Page<Event> events =
        client
            .events()
            .list(
                new ListEventsParams()
                    .type("payment.succeeded")
                    .from(Instant.now().minus(Duration.ofDays(1)))
                    .limit(10));
    for (Event e : events) {
      System.out.println(
          e.createdAt() + " " + e.id() + " " + e.payment().map(p -> p.id()).orElse(""));
    }
    if (!events.getData().isEmpty()) {
      Event detail = client.events().get(events.getData().get(0).id());
      for (Event.Delivery d : detail.deliveries()) {
        System.out.println(
            "  attempt "
                + d.attempt()
                + " "
                + d.status()
                + " HTTP "
                + (d.responseStatus() == null ? "-" : d.responseStatus())
                + " "
                + (d.latencyMs() == null ? "-" : d.latencyMs())
                + "ms");
      }
    }
  }
}
