package sn.tools.http.response;

import com.sun.net.httpserver.Headers;

public record HttpServerResponseRecord(int statusCode, Headers headers, byte[] body)
        implements HttpServerResponse {
}
