package sn.tools.http.context;

import java.util.Optional;

import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.HttpServerResponse;

public interface WebApplicationContext extends ApplicationContext {

    @Override
    default HttpServerResponse handle(HttpServerRequest request) throws Exception {
        Optional<HttpServerResponse> response = filter();
        if (response.isPresent()) {
            return response.get();
        }

        response = apiDispatch();
        if (response.isPresent()) {
            return response.get();
        }

        // TODO: Add support for static file serving
        throw new Exception("No handler found for request: " + request);
    }

    default Optional<HttpServerResponse> filter() {
        return Optional.empty();
    };

    default Optional<HttpServerResponse> apiDispatch() {
        return Optional.empty();
    };

}
