package sn.tools.http.response;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.Headers;

public record FileContentResponse(Path filePath) implements HttpServerResponse {

    public FileContentResponse {
        if (filePath == null) {
            throw new IllegalArgumentException("filePath cannot be null");
        }
        if (Files.notExists(filePath)) {
            throw new IllegalArgumentException("filePath does not exist: " + filePath);
        }
        if (!Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("filePath must be a regular file: " + filePath);
        }
    }

    @Override
    public int statusCode() {
        return 200;
    }

    @Override
    public Headers headers() {
        String contentType;
        try {
            contentType = Files.probeContentType(filePath);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to determine content type for file: " + filePath, e);
        }
        if (contentType == null) {
            contentType = "application/octet-stream";
        }
        Headers headers = new Headers();
        headers.add("Content-Type", contentType);
        return headers;
    }

    @Override
    public void writeBody(OutputStream os) throws IOException {
        Files.copy(filePath, os);
    }

    @Override
    public long bodyLength() {
        try {
            return Files.size(filePath);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to determine size for file: " + filePath, e);
        }
    }

}
