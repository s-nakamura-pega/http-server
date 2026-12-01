package sn.tools.http.request;

import java.net.URI;

import com.sun.net.httpserver.Headers;

public record HttpServerRequestRecord(HttpServerMethod method, URI uri, Headers headers, byte[] body)
        implements HttpServerRequest {
}
