package sn.tools.http.context;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.HttpServerResponse;
import sn.tools.http.response.HttpServerResponseRecord;
import com.sun.net.httpserver.Headers;

public interface WebApplicationContext extends ApplicationContext {

    @Override
    default HttpServerResponse handle(HttpServerRequest request) throws Exception {
        try {
            Optional<HttpServerResponse> response = filterHandle(request);
            if (response.isPresent()) {
                return response.get();
            }

            response = apiDispatchHandle(request);
            if (response.isPresent()) {
                return response.get();
            }

            Path staticPath = staticContentPath();
            if (staticPath != null) {
                Path filePath = staticPath.resolve(request.uri().getPath().substring(1)).normalize();
                if (filePath.equals(staticPath.resolve(basePath().substring(1)))) {
                    filePath = filePath.resolve("index.html");
                }
                if (filePath.startsWith(staticPath) && Files.isRegularFile(filePath)) {
                    String contentType = Files.probeContentType(filePath);
                    if (contentType == null) {
                        contentType = "application/octet-stream";
                    }
                    Headers headers = new Headers();
                    headers.add("Content-Type", contentType);
                    long contentLength = Files.size(filePath);
                    final Path finalFilePath = filePath;
                    return new HttpServerResponse() {

                        @Override
                        public int statusCode() {
                            return 200;
                        }

                        @Override
                        public Headers headers() {
                            return headers;
                        }

                        @Override
                        public void writeBody(OutputStream os) throws IOException {
                            Files.copy(finalFilePath, os);
                        }

                        @Override
                        public long bodyLength() {
                            return contentLength;
                        }

                    };
                } else {
                    return new HttpServerResponseRecord(404, new Headers(), new byte[0]);
                }
            } else {
                return new HttpServerResponseRecord(404, new Headers(), new byte[0]);
            }
        } catch (Exception e) {
            Optional<HttpServerResponse> response = errorHandle(request);
            if (response.isPresent()) {
                return response.get();
            }
            throw e;
        }
    }

    default Optional<HttpServerResponse> filterHandle(HttpServerRequest request) {
        return Optional.empty();
    };

    default Optional<HttpServerResponse> apiDispatchHandle(HttpServerRequest request) {
        return Optional.empty();
    };

    default Path staticContentPath() {
        return Paths.get("webapps", "static");
    };

    default Optional<HttpServerResponse> errorHandle(HttpServerRequest request) {
        return Optional.empty();
    };

}
