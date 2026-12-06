package sn.tools.http.request;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.function.BiConsumer;

import com.sun.net.httpserver.Headers;

public interface HttpServerRequest {

    public static final long DEFAULT_MAX_BODY_SIZE = 1024 * 1024 * 100L; // 100MB

    HttpServerMethod method();

    URI uri();

    Headers headers();

    InputStream body();

    default void readAll(BiConsumer<byte[], Integer> write, final long maxReadBodyLength) {
        try (InputStream is = body()) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = is.read(buffer)) != -1) {
                total += read;
                if (maxReadBodyLength > -1 && total > maxReadBodyLength) {
                    throw new ReadRequestBodyException(
                            "InputStream size exceeds limit: " + maxReadBodyLength + " bytes");
                }
                write.accept(Arrays.copyOf(buffer, read), read);
            }
        } catch (Exception e) {
            throw new ReadRequestBodyException("Failed to read request body", e);
        }
    }

    default byte[] bodyBytes(long maxReadBodyLength) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        readAll((buffer, length) -> out.write(buffer, 0, length), maxReadBodyLength);
        return out.toByteArray();
    }

    default byte[] bodyBytes() {
        return bodyBytes(DEFAULT_MAX_BODY_SIZE);
    }

    default String bodyString(long maxReadBodyLength, Charset charset) {
        return new String(bodyBytes(maxReadBodyLength), charset);
    }

    default String bodyString(Charset charset) {
        return new String(bodyBytes(), charset);
    }

    default String bodyString() {
        return bodyString(StandardCharsets.UTF_8);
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
