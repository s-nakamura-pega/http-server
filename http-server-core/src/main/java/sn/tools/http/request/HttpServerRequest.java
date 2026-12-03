package sn.tools.http.request;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;

import com.sun.net.httpserver.Headers;

public interface HttpServerRequest {

    HttpServerMethod method();

    URI uri();

    Headers headers();

    InputStream body();

    int maxReadBodyLength();

    default byte[] bodyBytes() {
        try (InputStream is = body()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int total = 0;
            int read;
            while ((read = is.read(buffer)) != -1) {
                total += read;
                if (total > maxReadBodyLength()) {
                    throw new ReadRequestBodyException(
                            "InputStream size exceeds limit: " + maxReadBodyLength() + " bytes");
                }
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        } catch (Exception e) {
            throw new ReadRequestBodyException("Failed to read request body", e);
        }
    }

    default String bodyString(Charset charset) {
        return new String(bodyBytes(), charset);
    }

    public static class ReadRequestBodyException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public ReadRequestBodyException(String message) {
            super(message);
        }

        public ReadRequestBodyException(String message, Throwable cause) {
            super(message, cause);
        }

    }

}
