package nowrongdoor.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nowrongdoor.json.JsonObject;
import nowrongdoor.model.SourceHealth;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.service.UnifiedResidentService;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class HealthHandler implements HttpHandler {
    private final UnifiedResidentService service;

    public HealthHandler(UnifiedResidentService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        Map<String, SourceHealth> upstreamHealth = service.getSystemHealth();

        JsonObject response = new JsonObject();
        response.put("status", "ok");
        response.put("service", "no-wrong-door-unified-gateway");

        JsonObject sources = new JsonObject();
        boolean allHealthy = true;
        for (Map.Entry<String, SourceHealth> entry : upstreamHealth.entrySet()) {
            sources.put(entry.getKey(), entry.getValue().toJsonObject());
            if (entry.getValue().status() != SourceStatus.UP) {
                allHealthy = false;
            }
        }

        response.put("all_sources_healthy", allHealthy);
        response.put("sources", sources);

        byte[] bytes = response.toPrettyJson(0).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
