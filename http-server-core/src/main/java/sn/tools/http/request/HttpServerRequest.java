package sn.tools.http.request;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.util.function.BiConsumer;

import com.sun.net.httpserver.Headers;

public interface HttpServerRequest {

    HttpServerMethod method();

    URI uri();

    Headers headers();

    InputStream body();

    default void readAll(BiConsumer<byte[], Integer> write, final int maxReadBodyLength) {
        try (InputStream is = body()) {
            byte[] buffer = new byte[8192];
            int total = 0;
            int read;
            while ((read = is.read(buffer)) != -1) {
                total += read;
                if (maxReadBodyLength > -1 && total > maxReadBodyLength) {
                    throw new ReadRequestBodyException(
                            "InputStream size exceeds limit: " + maxReadBodyLength + " bytes");
                }
                write.accept(buffer, read);
            }
        } catch (Exception e) {
            throw new ReadRequestBodyException("Failed to read request body", e);
        }
    }

    default byte[] bodyBytes(int maxReadBodyLength) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        readAll((buffer, length) -> out.write(buffer, 0, length), maxReadBodyLength);
        return out.toByteArray();
    }

    default byte[] bodyBytes() {
        return bodyBytes(1048576);
    }

    default String bodyString(int maxReadBodyLength, Charset charset) {
        return new String(bodyBytes(maxReadBodyLength), charset);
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
