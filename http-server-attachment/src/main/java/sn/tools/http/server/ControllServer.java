package sn.tools.http.server;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;

import sn.tools.http.context.ApplicationContext;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

public class ControllServer {

    private static final String PROPERTY_KEY_PORT = "server.port";
    private static final String PROPERTY_KEY_HOSTNAME = "server.hostname";
    private static final String PROPERTY_KEY_SSL_ENABLED = "server.ssl.enabled";
    private static final String PROPERTY_KEY_SSL_KEYSTORE = "server.ssl.keystore";
    private static final String PROPERTY_KEY_SSL_KEYSTORE_PASSWORD = "server.ssl.keystore.password";
    private static final String PROPERTY_KEY_SSL_PROTOCOL = "server.ssl.protocol";
    private static final String PROPERTY_KEY_SSL_KEYSTORE_PATH = "server.ssl.keystore.path";
    private static final String PROPERTY_KEY_STOP_WAITING_SECONDS = "server.stop.waiting.seconds";
    private static final String PROPERTY_KEY_APPLICATION_CONTEXTS_DEFINITION = "server.application.context.definition";

    private final Properties properties = new Properties();

    private HttpServer server;

    public ControllServer(Path propertiesPath) {
        try (InputStream is = Files.newInputStream(propertiesPath)) {
            properties.load(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load properties from " + propertiesPath, e);

        }
    }

    public void start() {
        // TODO: Load application contexts
        try {
            server = createServer();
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
        } catch (Exception e) {
            throw new RuntimeException("Failed to create server", e);
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(Integer.parseInt(properties.getProperty(PROPERTY_KEY_STOP_WAITING_SECONDS, "3")));
            System.out.println("Server stopped");
        }
    }

    private List<ApplicationContext> loadApplicationContexts() {
        String contextsDefinition = properties.getProperty(PROPERTY_KEY_APPLICATION_CONTEXTS_DEFINITION);
        if (contextsDefinition == null || contextsDefinition.isEmpty()) {
            throw new IllegalArgumentException("Application contexts definition is not specified in properties");
        }
        String[] definitionItems = contextsDefinition.split("#");
        if (definitionItems.length != 2) {
            throw new IllegalArgumentException("Application contexts definition is invalid: " + contextsDefinition);
        }
        List<ApplicationContext> contextList = new ArrayList<>();
        try {
            Class<?> contextClass = Class.forName(definitionItems[0], true, ControllServer.class.getClassLoader());
            Method getContextsMethod = contextClass.getMethod(definitionItems[1]);
            Object result = getContextsMethod.invoke(null);
            if (result instanceof List<?> resultList) {
                for (Object obj : resultList) {
                    if (obj instanceof ApplicationContext ac) {
                        contextList.add(ac);
                    } else {
                        throw new IllegalArgumentException("Invalid application context object: " + obj);
                    }
                }
            } else {
                throw new IllegalArgumentException(
                        "The method " + definitionItems[1] + " did not return a List<ApplicationContext>");
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load application contexts from definition: " + contextsDefinition, e);
        }
        return contextList;
    }

    private HttpServer createServer()
            throws IOException, KeyStoreException, NoSuchAlgorithmException, CertificateException,
            UnrecoverableKeyException, KeyManagementException {
        final int port = Integer.parseInt(properties.getProperty(PROPERTY_KEY_PORT, "8080"));
        final String hostname = properties.getProperty(PROPERTY_KEY_HOSTNAME, "localhost");
        final InetSocketAddress address = new InetSocketAddress(hostname, port);
        if (Boolean.parseBoolean(properties.getProperty(PROPERTY_KEY_SSL_ENABLED, "false"))) {
            // キーストア読み込み
            char[] password = properties.getProperty(PROPERTY_KEY_SSL_KEYSTORE_PASSWORD, "password").toCharArray();
            KeyStore ks = KeyStore.getInstance(properties.getProperty(PROPERTY_KEY_SSL_KEYSTORE, "JKS"));
            try (InputStream is = Files
                    .newInputStream(Paths.get(properties.getProperty(PROPERTY_KEY_SSL_KEYSTORE_PATH, "/server.jks")))) {
                ks.load(is, password);
            }
            // KeyManager作成
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, password);
            // SSLContext作成
            SSLContext sslContext = SSLContext.getInstance(properties.getProperty(PROPERTY_KEY_SSL_PROTOCOL, "TLS"));
            sslContext.init(kmf.getKeyManagers(), null, null);
            // HTTPSサーバー作成
            HttpsServer server = HttpsServer.create(address, 0);
            server.setHttpsConfigurator(
                    new HttpsConfigurator(sslContext) {
                        @Override
                        public void configure(HttpsParameters params) {
                            params.setSSLParameters(getSSLContext().getDefaultSSLParameters());
                        }
                    });
            return server;
        } else {
            return HttpServer.create(address, 0);
        }
    }

}
