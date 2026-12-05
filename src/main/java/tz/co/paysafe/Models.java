package tz.co.paysafe;

import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;

/**
 * Attaches the ApiResponse to a model record's {@code lastResponse} component without hand-written
 * withers.
 */
public final class Models {
  private Models() {}

  @SuppressWarnings("unchecked")
  public static <T> T withResponse(T record, ApiResponse response) {
    Class<?> type = record.getClass();
    if (!type.isRecord()) {
      return record;
    }
    RecordComponent[] components = type.getRecordComponents();
    Object[] args = new Object[components.length];
    Class<?>[] types = new Class<?>[components.length];
    boolean found = false;
    try {
      for (int i = 0; i < components.length; i++) {
        types[i] = components[i].getType();
        if (components[i].getName().equals("lastResponse") && types[i] == ApiResponse.class) {
          args[i] = response;
          found = true;
        } else {
          args[i] = components[i].getAccessor().invoke(record);
        }
      }
      if (!found) {
        return record;
      }
      Constructor<?> ctor = type.getDeclaredConstructor(types);
      return (T) ctor.newInstance(args);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException("Cannot attach response to " + type.getName(), e);
    }
  }
}
