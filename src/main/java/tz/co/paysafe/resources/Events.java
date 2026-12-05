package tz.co.paysafe.resources;

import java.util.Map;
import tz.co.paysafe.ApiResponse;
import tz.co.paysafe.Page;
import tz.co.paysafe.PaySafe;
import tz.co.paysafe.RequestOptions;
import tz.co.paysafe.Validate;
import tz.co.paysafe.models.Event;
import tz.co.paysafe.params.ListEventsParams;

public final class Events {
  private final PaySafe client;

  public Events(PaySafe client) {
    this.client = client;
  }

  public Page<Event> list(ListEventsParams params, RequestOptions options) {
    ListEventsParams p = params == null ? new ListEventsParams() : params;
    Validate.enumValue(p.getType(), "type", Event.TYPES);
    if (p.getResourceId() != null) {
      Validate.id(p.getResourceId(), "resourceId");
    }
    Map<String, String> q = Resources.query(p);
    Resources.put(q, "type", p.getType());
    Resources.put(q, "from", p.getFrom());
    Resources.put(q, "to", p.getTo());
    Resources.put(q, "resourceId", p.getResourceId());
    ApiResponse r = client.send("GET", Resources.path("events"), q, null, options);
    return Page.fromResponse(
        r,
        Event.class,
        cursor -> {
          ListEventsParams next =
              new ListEventsParams()
                  .type(p.getType())
                  .from(p.getFrom())
                  .to(p.getTo())
                  .resourceId(p.getResourceId())
                  .cursor(cursor);
          if (p.getLimit() != null) {
            next.limit(p.getLimit());
          }
          return list(next, options);
        });
  }

  public Page<Event> list(ListEventsParams params) {
    return list(params, null);
  }

  /** The event plus every delivery attempt to your endpoints. */
  public Event get(String id, RequestOptions options) {
    return Resources.decode(
        client.send("GET", Resources.path("events", Validate.id(id, "id")), null, null, options),
        Event.class);
  }

  public Event get(String id) {
    return get(id, null);
  }
}
