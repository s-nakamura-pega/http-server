package sn.tools.http.response;

import java.io.IOException;
import java.io.OutputStream;

import com.sun.net.httpserver.Headers;

public interface HttpServerResponse {

    int statusCode();

    Headers headers();

    void writeBody(OutputStream os) throws IOException;

    long bodyLength();

}
