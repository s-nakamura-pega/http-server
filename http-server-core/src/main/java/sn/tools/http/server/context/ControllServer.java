package sn.tools.http.server.context;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

public class ControllServer {

    private static final String PROPERTY_KEY_PORT = "server.port";
    private static final String PROPERTY_KEY_SSL_ENABLED = "server.ssl";

    private final Properties properties = new Properties();

    private HttpServer server;

    public ControllServer(Path propertiesPath) {
        try (InputStream is = Files.newInputStream(propertiesPath)) {
            properties.load(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load properties from " + propertiesPath, e);

        }
    }

    public void start() throws IOException {

        HttpServer server = createServer();

        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String response = "Hello World";

                exchange.sendResponseHeaders(200, response.length());

                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            }
        });

        server.start();
        System.out.println("Server started on port 8080");
    }

    private HttpServer createServer() throws IOException {
        int port = Integer.parseInt(properties.getProperty(PROPERTY_KEY_PORT, "8080"));
        return HttpServer.create(new InetSocketAddress(port), 0);
    }

}
