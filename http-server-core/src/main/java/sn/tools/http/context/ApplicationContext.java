package sn.tools.http.context;

import java.nio.file.Path;

import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.HttpServerResponse;

public interface ApplicationContext {

    default void initialize() throws Exception {
    }

    default void close() throws Exception {
    }

    default void setServerResourcesPath(Path serverResourcesPath) {
    }

    String basePath();

    HttpServerResponse handle(HttpServerRequest request) throws Exception;

}
