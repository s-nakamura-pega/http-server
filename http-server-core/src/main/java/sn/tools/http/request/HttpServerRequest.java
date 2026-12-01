package sn.tools.http.request;

import java.net.URI;

import com.sun.net.httpserver.Headers;

public interface HttpServerRequest {

    HttpServerMethod method();

    URI uri();

    Headers headers();

    byte[] body();

}
