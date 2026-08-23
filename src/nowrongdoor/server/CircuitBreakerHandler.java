package nowrongdoor.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nowrongdoor.json.JsonObject;
import nowrongdoor.resilience.CircuitBreaker;
import nowrongdoor.service.UnifiedResidentService;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class CircuitBreakerHandler implements HttpHandler {
    private final UnifiedResidentService service;

    public CircuitBreakerHandler(UnifiedResidentService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        CircuitBreaker cb = service.getBenefitsAdapter().getCircuitBreaker();
        String method = exchange.getRequestMethod();

        if ("POST".equalsIgnoreCase(method)) {
            cb.reset();
            JsonObject res = new JsonObject();
            res.put("message", "Circuit breaker reset to CLOSED");
            res.put("state", cb.getState().name());
            sendJson(exchange, 200, res.toPrettyJson(0));
            return;
        }

        JsonObject response = new JsonObject();
        response.put("circuit_breaker_name", cb.getName());
        response.put("state", cb.getState().name());
        response.put("consecutive_failures", cb.getConsecutiveFailures());
        response.put("allows_execution", cb.allowExecution());

        sendJson(exchange, 200, response.toPrettyJson(0));
    }

    private void sendJson(HttpExchange exchange, int statusCode, String responseBody) throws IOException {
        byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
