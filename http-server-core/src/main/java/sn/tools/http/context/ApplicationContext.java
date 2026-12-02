package sn.tools.http.context;

import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.HttpServerResponse;

public interface ApplicationContext {

    String basePath();

    HttpServerResponse handle(HttpServerRequest request) throws Exception;

}
