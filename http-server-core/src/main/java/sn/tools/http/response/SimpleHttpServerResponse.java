package sn.tools.http.response;

import java.io.IOException;
import java.io.OutputStream;

import com.sun.net.httpserver.Headers;

public record SimpleHttpServerResponse(int statusCode, Headers headers, byte[] body)
                implements HttpServerResponse {

        @Override
        public void writeBody(OutputStream os) throws IOException {
                os.write(body);
        }

        @Override
        public long bodyLength() {
                return body.length;
        }

}
