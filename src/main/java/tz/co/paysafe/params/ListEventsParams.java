package tz.co.paysafe.params;

import java.time.Instant;

public final class ListEventsParams extends ListParams<ListEventsParams> {
  private String type;
  private Instant from;
  private Instant to;
  private String resourceId;

  public ListEventsParams type(String v) {
    this.type = v;
    return this;
  }

  public ListEventsParams from(Instant v) {
    this.from = v;
    return this;
  }

  public ListEventsParams to(Instant v) {
    this.to = v;
    return this;
  }

  public ListEventsParams resourceId(String v) {
    this.resourceId = v;
    return this;
  }

  public String getType() {
    return type;
  }

  public Instant getFrom() {
    return from;
  }

  public Instant getTo() {
    return to;
  }

  public String getResourceId() {
    return resourceId;
  }
}
