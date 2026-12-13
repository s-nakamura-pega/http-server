package sn.tools.http.context;

import java.nio.file.Path;
import java.util.Optional;

import sn.tools.http.request.BodyCacheRequest;
import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.FileContentResponse;
import sn.tools.http.response.HttpServerResponse;
import sn.tools.http.response.SimpleHttpServerResponse;
import com.sun.net.httpserver.Headers;

public interface WebApplicationContext extends ApplicationContext {

    @Override
    default HttpServerResponse handle(HttpServerRequest request) throws Exception {
        HttpServerRequest cachedRequest = new BodyCacheRequest(request.method(), request.uri(), request.headers(),
                request.bodyBytes(maxRequestBodySize()));
        try {
            Optional<HttpServerResponse> response = filterHandle(cachedRequest);
            if (response.isPresent()) {
                return response.get();
            }

            response = apiDispatchHandle(cachedRequest);
            if (response.isPresent()) {
                return response.get();
            }

            Path staticPath = staticContentPath();
            if (staticPath != null) {
                Path filePath = staticPath.resolve(request.uri().getPath().replaceFirst(basePath(), "")).normalize();
                if (filePath.equals(staticPath)) {
                    filePath = filePath.resolve("index.html");
                }
                if (filePath.startsWith(staticPath)) {
                    return new FileContentResponse(filePath);
                } else {
                    return new SimpleHttpServerResponse(404, new Headers(), new byte[0]);
                }
            } else {
                return new SimpleHttpServerResponse(404, new Headers(), new byte[0]);
            }
        } catch (Exception e) {
            Optional<HttpServerResponse> response = errorHandle(cachedRequest);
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
        return getApplicationResourcesPath().resolve(basePath().substring(1)).resolve("static");
    };

    default Optional<HttpServerResponse> errorHandle(HttpServerRequest request) {
        return Optional.empty();
    };

    default long maxRequestBodySize() {
        return HttpServerRequest.DEFAULT_MAX_BODY_SIZE;
    }

    Path getApplicationResourcesPath();

}
