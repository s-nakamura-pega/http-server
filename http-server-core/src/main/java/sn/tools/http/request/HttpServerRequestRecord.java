package sn.tools.http.request;

import java.io.InputStream;
import java.net.URI;

import com.sun.net.httpserver.Headers;

public record HttpServerRequestRecord(HttpServerMethod method, URI uri, Headers headers, InputStream body,
                int maxReadBodyLength) implements HttpServerRequest {
}
