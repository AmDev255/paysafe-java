package tz.co.paysafe;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;
import tz.co.paysafe.errors.ApiException;

/**
 * One page of a cursor-paginated list. Iterate it for its items; {@link #autoPagingIterable()}
 * walks every page.
 */
public final class Page<T> implements Iterable<T> {
  private final List<T> data;
  private final boolean hasMore;
  private final String nextCursor;
  private final ApiResponse lastResponse;
  private final Function<String, Page<T>> next;

  Page(
      List<T> data,
      boolean hasMore,
      String nextCursor,
      ApiResponse lastResponse,
      Function<String, Page<T>> next) {
    this.data = Collections.unmodifiableList(data);
    this.hasMore = hasMore;
    this.nextCursor = nextCursor;
    this.lastResponse = lastResponse;
    this.next = next;
  }

  public static <T> Page<T> fromResponse(
      ApiResponse response, Class<T> type, Function<String, Page<T>> next) {
    JsonNode root = Json.tree(response.body());
    List<T> items = new ArrayList<>();
    boolean hasMore = false;
    String cursor = null;
    if (root != null && root.isObject()) {
      JsonNode data = root.get("data");
      if (data != null && data.isArray()) {
        for (JsonNode item : data) {
          try {
            T value = Json.mapper().treeToValue(item, type);
            items.add(Models.withResponse(value, response));
          } catch (IOException e) {
            throw new ApiException(
                response.status(),
                "invalid_json",
                "The API returned a body this SDK could not parse",
                response.requestId(),
                null,
                null,
                null,
                response.headers(),
                null,
                response.rateLimit());
          }
        }
      }
      hasMore = root.path("has_more").asBoolean(false);
      JsonNode c = root.get("next_cursor");
      cursor = c != null && c.isTextual() ? c.asText() : null;
    }
    return new Page<>(items, hasMore, cursor, response, next);
  }

  public List<T> getData() {
    return data;
  }

  public boolean hasMore() {
    return hasMore;
  }

  public String getNextCursor() {
    return nextCursor;
  }

  public ApiResponse getLastResponse() {
    return lastResponse;
  }

  public int size() {
    return data.size();
  }

  /** The following page, or null when this was the last one. */
  public Page<T> nextPage() {
    if (!hasMore || nextCursor == null || next == null) {
      return null;
    }
    return next.apply(nextCursor);
  }

  @Override
  public Iterator<T> iterator() {
    return data.iterator();
  }

  /** Every item on this page and all following pages, fetched lazily. */
  public Iterable<T> autoPagingIterable() {
    return () ->
        new Iterator<>() {
          private Page<T> page = Page.this;
          private Iterator<T> items = Page.this.data.iterator();

          @Override
          public boolean hasNext() {
            while (!items.hasNext()) {
              page = page.nextPage();
              if (page == null) {
                return false;
              }
              items = page.data.iterator();
            }
            return true;
          }

          @Override
          public T next() {
            if (!hasNext()) {
              throw new NoSuchElementException();
            }
            return items.next();
          }
        };
  }
}
