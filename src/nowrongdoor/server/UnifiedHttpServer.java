package nowrongdoor.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import nowrongdoor.config.AppConfig;
import nowrongdoor.json.JsonObject;
import nowrongdoor.service.UnifiedResidentService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class UnifiedHttpServer {
    private final AppConfig config;
    private final UnifiedResidentService service;
    private HttpServer server;

    public UnifiedHttpServer(AppConfig config, UnifiedResidentService service) {
        this.config = config;
        this.service = service;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(config.getServerPort()), 0);

        ResidentHandler residentHandler = new ResidentHandler(service);
        BenefitsHandler benefitsHandler = new BenefitsHandler(service);
        HealthHandler healthHandler = new HealthHandler(service);
        CircuitBreakerHandler cbHandler = new CircuitBreakerHandler(service);

        server.createContext("/api/residents", residentHandler);
        server.createContext("/api/benefits", benefitsHandler);
        server.createContext("/api/health", healthHandler);
        server.createContext("/api/circuit-breaker", cbHandler);
        server.createContext("/", new RootHandler());

        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();

        System.out.println("===================================================================");
        System.out.println("  No Wrong Door — Unified Resident Gateway running on port " + config.getServerPort());
        System.out.println("  - Upstream REST: " + config.getRestServiceUrl());
        System.out.println("  - Upstream XML:  " + config.getXmlServiceUrl());
        System.out.println("  - Cache TTL:     " + (config.getCacheTtlMillis() / 1000) + "s");
        System.out.println("  - Circuit Breaker: Failures=" + config.getCircuitBreakerThreshold() + ", Reset=" + (config.getCircuitBreakerResetTimeoutMillis() / 1000) + "s");
        System.out.println("===================================================================");
        System.out.println("  Endpoints:");
        System.out.println("    GET  http://127.0.0.1:" + config.getServerPort() + "/api/residents/<id>");
        System.out.println("    GET  http://127.0.0.1:" + config.getServerPort() + "/api/residents?query=<search>&page=1");
        System.out.println("    GET  http://127.0.0.1:" + config.getServerPort() + "/api/benefits/<ref>");
        System.out.println("    GET  http://127.0.0.1:" + config.getServerPort() + "/api/health");
        System.out.println("    GET  http://127.0.0.1:" + config.getServerPort() + "/api/circuit-breaker");
        System.out.println("===================================================================");
    }

    public void stop() {
        if (server != null) {
            server.stop(1);
        }
        if (service != null) {
            service.shutdown();
        }
    }

    private static class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestURI().getPath().equals("/")) {
                JsonObject err = new JsonObject();
                err.put("error", "not_found");
                err.put("message", "Unknown route: " + exchange.getRequestURI().getPath());
                byte[] b = err.toJson().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(404, b.length);
                try (OutputStream os = exchange.getResponseBody()) { os.write(b); }
                return;
            }

            JsonObject welcome = new JsonObject();
            welcome.put("service", "No Wrong Door — Unified Resident Gateway");
            welcome.put("status", "running");
            JsonObject endpoints = new JsonObject();
            endpoints.put("get_resident", "/api/residents/{id}");
            endpoints.put("search_residents", "/api/residents?query={query}&page=1&page_size=25");
            endpoints.put("get_benefit", "/api/benefits/{ref}");
            endpoints.put("health_check", "/api/health");
            endpoints.put("circuit_breaker", "/api/circuit-breaker");
            welcome.put("endpoints", endpoints);

            byte[] b = welcome.toPrettyJson(0).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.sendResponseHeaders(200, b.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(b);
            }
        }
    }
}
