package nowrongdoor.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import nowrongdoor.json.JsonArray;
import nowrongdoor.json.JsonObject;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.model.UnifiedResidentView;
import nowrongdoor.service.UnifiedResidentService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResidentHandler implements HttpHandler {
    private final UnifiedResidentService service;

    public ResidentHandler(UnifiedResidentService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if (!"GET".equalsIgnoreCase(method)) {
            sendJson(exchange, 405, errorJson("Method Not Allowed", "Only GET method is supported"));
            return;
        }

        URI requestUri = exchange.getRequestURI();
        String path = requestUri.getPath();

        if (path.startsWith("/api/residents/")) {
            // Single resident lookup: /api/residents/{id}
            String id = path.substring("/api/residents/".length()).trim();
            if (id.isEmpty()) {
                sendJson(exchange, 400, errorJson("Bad Request", "Resident ID must be provided"));
                return;
            }

            UnifiedResidentView view = service.getUnifiedResident(id);
            if (view.resident() == null &&
                view.systemStatus().sources().get("resident_index").status() == SourceStatus.NOT_FOUND) {
                sendJson(exchange, 404, errorJson("not_found", "Resident '" + id + "' not found in resident index"));
                return;
            }

            sendJson(exchange, 200, view.toJsonObject().toPrettyJson(0));
        } else if (path.equals("/api/residents") || path.equals("/api/residents/")) {
            // Paginated search/list
            Map<String, String> queryParams = parseQueryParams(requestUri.getRawQuery());
            String query = queryParams.getOrDefault("query", queryParams.getOrDefault("search", ""));
            int page = parsePositiveInt(queryParams.get("page"), 1);
            int pageSize = parsePositiveInt(queryParams.get("page_size"), 25);

            int total = service.getTotalResidentCount(query);
            int totalPages = (int) Math.ceil((double) total / pageSize);
            List<UnifiedResidentView> list = service.searchResidents(query, page, pageSize);

            JsonObject response = new JsonObject();
            response.put("page", page);
            response.put("page_size", pageSize);
            response.put("total", total);
            response.put("total_pages", totalPages);
            response.put("has_more", page < totalPages);

            JsonArray residentsArray = new JsonArray();
            for (UnifiedResidentView view : list) {
                residentsArray.add(view.toJsonObject());
            }
            response.put("residents", residentsArray);

            if (!list.isEmpty() && list.get(0).systemStatus() != null) {
                response.put("system_status", list.get(0).systemStatus().toJsonObject());
            }

            sendJson(exchange, 200, response.toPrettyJson(0));
        } else {
            sendJson(exchange, 404, errorJson("not_found", "No such endpoint: " + path));
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, String responseBody) throws IOException {
        byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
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

    private Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isEmpty()) return params;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, val);
            }
        }
        return params;
    }

    private int parsePositiveInt(String value, int defaultValue) {
        if (value == null) return defaultValue;
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
