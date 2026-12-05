package tz.co.paysafe;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Sends one HTTP request. The default wraps {@link HttpClient}; tests supply a fake. */
@FunctionalInterface
public interface HttpTransport {
  HttpResponse<byte[]> send(HttpRequest request) throws IOException, InterruptedException;

  static HttpTransport of(HttpClient client) {
    return request -> client.send(request, HttpResponse.BodyHandlers.ofByteArray());
  }
}
