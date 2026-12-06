package sn.tools.http.request;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;

import com.sun.net.httpserver.Headers;

public record BodyCacheRequest(HttpServerMethod method, URI uri, Headers headers, byte[] bodyBytes)
        implements HttpServerRequest {

    @Override
    public InputStream body() {
        return new ByteArrayInputStream(bodyBytes);
    }

}
