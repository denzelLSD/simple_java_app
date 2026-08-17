import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Minimal HTTP server with zero external dependencies (uses the JDK's
 * built-in com.sun.net.httpserver package). This keeps the build fast
 * and container-friendly for OpenShift deployment.
 */
public class Main {

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        String hostname = System.getenv().getOrDefault("HOSTNAME", "unknown");

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> respond(exchange, 200,
                "{\"message\":\"Hello from OpenShift!\",\"host\":\"" + hostname
                        + "\",\"time\":\"" + Instant.now() + "\"}"));

        server.createContext("/health", exchange -> respond(exchange, 200, "{\"status\":\"UP\"}"));

        server.setExecutor(null); // default executor
        System.out.println("Server started on port " + port);
        server.start();
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
