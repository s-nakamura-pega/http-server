package sn.tools.http.request;

import java.io.InputStream;
import java.net.URI;

import com.sun.net.httpserver.Headers;

public record SimpleHttpServerRequest(HttpServerMethod method, URI uri, Headers headers, InputStream body)
                implements HttpServerRequest {
}
