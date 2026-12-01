package sn.tools.http.response;

import com.sun.net.httpserver.Headers;

public interface HttpServerResponse {

    int statusCode();

    Headers headers();

    byte[] body();

}
