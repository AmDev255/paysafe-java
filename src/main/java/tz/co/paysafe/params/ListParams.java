package tz.co.paysafe.params;

/** Common list filters. Subclasses add resource-specific filters. */
public class ListParams<T extends ListParams<T>> {
  private Integer limit;
  private String cursor;

  @SuppressWarnings("unchecked")
  public T limit(int limit) {
    this.limit = limit;
    return (T) this;
  }

  @SuppressWarnings("unchecked")
  public T cursor(String cursor) {
    this.cursor = cursor;
    return (T) this;
  }

  public Integer getLimit() {
    return limit;
  }

  public String getCursor() {
    return cursor;
  }

  /** A plain instance for resources without extra filters. */
  public static final class Simple extends ListParams<Simple> {}
}
