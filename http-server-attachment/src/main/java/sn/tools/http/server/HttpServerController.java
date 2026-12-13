package sn.tools.http.server;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.URL;
import java.net.URLClassLoader;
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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;

import sn.tools.http.context.ApplicationContext;
import sn.tools.http.request.HttpServerMethod;
import sn.tools.http.request.HttpServerRequest;
import sn.tools.http.request.SimpleHttpServerRequest;
import sn.tools.http.response.HttpServerResponse;
import sn.tools.http.response.SimpleHttpServerResponse;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;

public class HttpServerController {

    private static final String PROPERTY_KEY_NAME = "server.name";
    private static final String PROPERTY_KEY_PORT = "server.port";
    private static final String PROPERTY_KEY_HOSTNAME = "server.hostname";
    private static final String PROPERTY_KEY_SSL_ENABLED = "server.ssl.enabled";
    private static final String PROPERTY_KEY_SSL_KEYSTORE = "server.ssl.keystore";
    private static final String PROPERTY_KEY_SSL_KEY_PASSWORD = "server.ssl.key.password";
    private static final String PROPERTY_KEY_SSL_KEY_ALGORITHM = "server.ssl.key.algorithm";
    private static final String PROPERTY_KEY_SSL_PROTOCOL = "server.ssl.protocol";
    private static final String PROPERTY_KEY_SSL_KEYSTORE_PATH = "server.ssl.keystore.path";
    private static final String PROPERTY_KEY_STOP_WAITING_SECONDS = "server.stop.waiting.seconds";
    private static final String PROPERTY_KEY_MODULES_PATH = "server.modules.path";
    private static final String PROPERTY_KEY_APPLICATION_CONTEXTS_DEFINITION = "server.application.contexts.definition";

    private final Properties properties = new Properties();
    private final Path propertiesPath;

    private HttpServer server;
    private ExecutorService executor;
    private final List<ApplicationContext> contextList = new ArrayList<>();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    public HttpServerController(Path propertiesPath) {
        this.propertiesPath = propertiesPath;
        loadProperties();
    }

    public void loadProperties() {
        try (InputStream is = Files.newInputStream(propertiesPath)) {
            properties.load(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load properties from " + propertiesPath, e);
        }
    }

    public void start() {
        if (!isRunning.compareAndSet(false, true)) {
            throw new IllegalStateException("Server is already running");
        }
        try {
            contextList.clear();
            contextList.addAll(getApplicationContextList());
            contextList.forEach(context -> {
                try {
                    context.initialize();
                } catch (Exception e) {
                    throw new RuntimeException(
                            "Failed to initialize application context: " + context.getClass().getName(),
                            e);
                }
                System.out.println("Loaded application context: " + context.getClass().getName() + " with base path: "
                        + context.basePath());
            });
            try {
                server = createServer();
                executor = Executors.newVirtualThreadPerTaskExecutor();
                server.setExecutor(executor);
            } catch (UnrecoverableKeyException | KeyManagementException | KeyStoreException | NoSuchAlgorithmException
                    | CertificateException | IOException e) {
                throw new RuntimeException("Failed to create HTTP server", e);
            }
            contextList.forEach(context -> {
                server.createContext(context.basePath(), new HttpHandler() {
                    @Override
                    public void handle(HttpExchange exchange) throws IOException {
                        HttpServerResponse response;
                        try {
                            HttpServerRequest request = new SimpleHttpServerRequest(
                                    HttpServerMethod.valueOf(exchange.getRequestMethod()),
                                    exchange.getRequestURI(),
                                    exchange.getRequestHeaders(), exchange.getRequestBody());
                            response = context.handle(request);
                        } catch (Exception e) {
                            e.printStackTrace();
                            response = new SimpleHttpServerResponse(
                                    500,
                                    new Headers(),
                                    "Internal Server Error".getBytes());
                        }
                        if (response.bodyLength() < 1) {
                            response = new SimpleHttpServerResponse(
                                    response.statusCode(),
                                    response.headers(),
                                    new byte[0]);
                        }
                        exchange.getResponseHeaders().putAll(response.headers());
                        exchange.sendResponseHeaders(response.statusCode(), response.bodyLength());
                        try (OutputStream os = exchange.getResponseBody();) {
                            response.writeBody(os);
                        }
                    }
                });
            });
            server.start();
            System.out.println("Server started on " + server.getAddress());
        } catch (Exception e) {
            for (ApplicationContext context : contextList) {
                try {
                    context.close();
                } catch (Exception ignore) {
                }
            }
            isRunning.set(false);
            throw e;
        }
    }

    public void stop() {
        if (!isRunning.compareAndSet(true, false)) {
            return;
        }
        if (server != null) {
            server.stop(getStopWaitingSeconds());
            if (executor != null) {
                executor.shutdown();
                try {
                    boolean terminated = executor.awaitTermination(getStopWaitingSeconds() + 1, TimeUnit.SECONDS);
                    if (!terminated) {
                        System.err.println("Executor did not terminate in time");
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
        System.out.println("Server stopped");
        for (ApplicationContext context : contextList) {
            try {
                context.close();
                System.out.println("Closed application context: " + context.getClass().getName());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        server = null;
        executor = null;
        contextList.clear();

    }

    private List<ApplicationContext> getApplicationContextList() {
        String contextsDefinition = getApplicationContextsDefinition();
        if (contextsDefinition == null || contextsDefinition.isEmpty()) {
            throw new IllegalArgumentException("Application contexts definition is not specified in properties");
        }
        String[] definitionItems = contextsDefinition.split("#");
        if (definitionItems.length != 2) {
            throw new IllegalArgumentException("Application contexts definition is invalid: " + contextsDefinition);
        }
        List<ApplicationContext> contextList = new ArrayList<>();
        try {
            ClassLoader classLoader = getClassLoader();
            Class<?> contextClass = Class.forName(definitionItems[0], true, classLoader);
            Method getContextsMethod = contextClass.getMethod(definitionItems[1]);
            Object result = getContextsMethod.invoke(null);
            if (result instanceof List<?> resultList) {
                for (Object obj : resultList) {
                    if (obj instanceof ApplicationContext ac) {
                        ac.setServerResourcesPath(getServerResourcesPath().resolve("webapps"));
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

    private ClassLoader getClassLoader() {
        String modulesPath = getModulesPath();
        if (modulesPath == null || modulesPath.isEmpty()) {
            return HttpServerController.class.getClassLoader();
        }
        try {
            Path modulesDir = getServerResourcesPath().resolve(modulesPath).normalize();
            if (!Files.exists(modulesDir) || !Files.isDirectory(modulesDir)) {
                throw new IllegalArgumentException("Modules path does not exist or is not a directory: " + modulesDir);
            }
            List<URL> urls = new ArrayList<>();
            try (Stream<Path> stream = Files.list(modulesDir)) {
                stream.filter(path -> path.toString().endsWith(".jar")).forEach(path -> {
                    try {
                        urls.add(path.toUri().toURL());
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to convert module path to URL: " + path, e);
                    }
                });
            }
            return new URLClassLoader(urls.toArray(new URL[0]), HttpServerController.class.getClassLoader());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create class loader for modules path: " + modulesPath, e);
        }
    }

    private HttpServer createServer()
            throws IOException, KeyStoreException, NoSuchAlgorithmException, CertificateException,
            UnrecoverableKeyException, KeyManagementException {
        final InetSocketAddress address = new InetSocketAddress(getHostname(), getPort());
        if (isSslEnabled()) {
            // キーストア読み込み
            char[] password = getSslKeyPassword().toCharArray();
            KeyStore ks = KeyStore.getInstance(getSslKeystore());
            try (InputStream is = Files.newInputStream(Paths.get(getSslKeystorePath()))) {
                ks.load(is, password);
            }
            // KeyManager作成
            KeyManagerFactory kmf = KeyManagerFactory.getInstance(getSslKeyAlgorithm());
            kmf.init(ks, password);
            // SSLContext作成
            SSLContext sslContext = SSLContext.getInstance(getSslProtocol());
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

    public Properties getProperties() {
        return properties;
    }

    public Path getPropertiesPath() {
        return propertiesPath;
    }

    public String getServerName() {
        return properties.getProperty(PROPERTY_KEY_NAME);
    }

    public Path getServerResourcesPath() {
        return Paths.get("servers", getServerName());
    }

    public int getPort() {
        return Integer.parseInt(properties.getProperty(PROPERTY_KEY_PORT, "8080"));
    }

    public String getHostname() {
        return properties.getProperty(PROPERTY_KEY_HOSTNAME, "localhost");
    }

    public boolean isSslEnabled() {
        return Boolean.parseBoolean(properties.getProperty(PROPERTY_KEY_SSL_ENABLED, "false"));
    }

    public String getSslKeystore() {
        return properties.getProperty(PROPERTY_KEY_SSL_KEYSTORE, "JKS");
    }

    public String getSslKeyPassword() {
        return properties.getProperty(PROPERTY_KEY_SSL_KEY_PASSWORD);
    }

    public String getSslKeyAlgorithm() {
        return properties.getProperty(PROPERTY_KEY_SSL_KEY_ALGORITHM, KeyManagerFactory.getDefaultAlgorithm());
    }

    public String getSslProtocol() {
        return properties.getProperty(PROPERTY_KEY_SSL_PROTOCOL, "TLS");
    }

    public String getSslKeystorePath() {
        return properties.getProperty(PROPERTY_KEY_SSL_KEYSTORE_PATH, "/server.jks");
    }

    public int getStopWaitingSeconds() {
        return Integer.parseInt(properties.getProperty(PROPERTY_KEY_STOP_WAITING_SECONDS, "3"));
    }

    public String getModulesPath() {
        return properties.getProperty(PROPERTY_KEY_MODULES_PATH);
    }

    public String getApplicationContextsDefinition() {
        return properties.getProperty(PROPERTY_KEY_APPLICATION_CONTEXTS_DEFINITION);
    }

    public boolean isRunning() {
        return isRunning.get();
    }

}
