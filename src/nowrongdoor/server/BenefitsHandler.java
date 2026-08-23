package nowrongdoor.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nowrongdoor.adapter.FetchResult;
import nowrongdoor.json.JsonObject;
import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.service.UnifiedResidentService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public class BenefitsHandler implements HttpHandler {
    private final UnifiedResidentService service;

    public BenefitsHandler(UnifiedResidentService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, errorJson("Method Not Allowed", "Only GET method is supported"));
            return;
        }

        URI requestUri = exchange.getRequestURI();
        String path = requestUri.getPath();

        if (path.startsWith("/api/benefits/")) {
            String ref = path.substring("/api/benefits/".length()).trim();
            if (ref.isEmpty()) {
                sendJson(exchange, 400, errorJson("Bad Request", "Benefit Reference must be provided"));
                return;
            }

            FetchResult<BenefitRecord> result = service.getBenefitsAdapter().getBenefitByRef(ref);

            if (result.health().status() == SourceStatus.NOT_FOUND) {
                sendJson(exchange, 404, errorJson("not_found", "Benefit record '" + ref + "' not found"));
                return;
            }

            JsonObject response = new JsonObject();
            if (result.data() != null) {
                response.put("benefit", result.data().toJsonObject());
            } else {
                response.putNull("benefit");
            }
            response.put("source_health", result.health().toJsonObject());

            sendJson(exchange, 200, response.toPrettyJson(0));
        } else {
            sendJson(exchange, 404, errorJson("not_found", "No such endpoint: " + path));
        }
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

    private String errorJson(String error, String message) {
        JsonObject obj = new JsonObject();
        obj.put("error", error);
        obj.put("message", message);
        return obj.toJson();
    }
}
