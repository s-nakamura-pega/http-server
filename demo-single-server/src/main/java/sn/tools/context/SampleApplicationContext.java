package sn.tools.context;

import java.io.InputStream;
import java.net.URL;

import com.sun.net.httpserver.Headers;

import sn.tools.http.context.ApplicationContext;
import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.response.HttpServerResponse;
import sn.tools.http.response.HttpServerResponseRecord;

public class SampleApplicationContext implements ApplicationContext {

    @Override
    public String basePath() {
        return "/";
    }

    @Override
    public HttpServerResponse handle(HttpServerRequest request) throws Exception {
        URL url = getClass().getClassLoader().getResource("html/sample.html");
        if (url == null) {
            return new HttpServerResponseRecord(404, new Headers(), "Not Found".getBytes());
        }
        try (InputStream is = url.openStream()) {
            byte[] content = is.readAllBytes();
            Headers headers = new Headers();
            headers.add("Content-Type", "text/html; charset=UTF-8");
            return new HttpServerResponseRecord(200, headers, content);
        }
    }

}
