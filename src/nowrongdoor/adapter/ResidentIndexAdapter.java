package nowrongdoor.adapter;

import nowrongdoor.json.JsonArray;
import nowrongdoor.json.JsonObject;
import nowrongdoor.json.JsonParser;
import nowrongdoor.json.JsonValue;
import nowrongdoor.model.ResidentRecord;
import nowrongdoor.model.SourceHealth;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.resilience.ExpiringCache;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ResidentIndexAdapter {
    private static final String SOURCE_NAME = "resident_index";

    private final String baseUrl;
    private final HttpClient httpClient;
    private final ExpiringCache<String, ResidentRecord> residentCache;
    private final ExpiringCache<String, List<ResidentRecord>> listCache;
    private final Duration requestTimeout;

    public ResidentIndexAdapter(String baseUrl, Duration requestTimeout, long cacheTtlMillis) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.requestTimeout = requestTimeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.residentCache = new ExpiringCache<>(cacheTtlMillis);
        this.listCache = new ExpiringCache<>(cacheTtlMillis);
    }

    public ResidentIndexAdapter(String baseUrl) {
        this(baseUrl, Duration.ofSeconds(4), 60_000);
    }

    public FetchResult<ResidentRecord> getResidentById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return FetchResult.notFound(SOURCE_NAME, 0, "N/A");
        }

        // Check cache
        ResidentRecord cached = residentCache.get(id);
        if (cached != null) {
            return FetchResult.success(cached, SOURCE_NAME, 0, true, "N/A");
        }

        long start = System.currentTimeMillis();
        String url = baseUrl + "/residents/" + id;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(requestTimeout)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long latency = System.currentTimeMillis() - start;

            if (response.statusCode() == 200) {
                JsonValue val = JsonParser.parse(response.body());
                if (val instanceof JsonObject jo) {
                    ResidentRecord record = ResidentRecord.fromJson(jo);
                    residentCache.put(id, record);
                    return FetchResult.success(record, SOURCE_NAME, latency, false, "N/A");
                }
                return FetchResult.degraded(null, SOURCE_NAME, latency, "Invalid JSON structure from resident index", 1, "N/A");
            } else if (response.statusCode() == 404) {
                return FetchResult.notFound(SOURCE_NAME, latency, "N/A");
            } else {
                return FetchResult.degraded(null, SOURCE_NAME, latency, "HTTP " + response.statusCode() + " from resident index: " + response.body(), 1, "N/A");
            }
        } catch (IOException | InterruptedException e) {
            long latency = System.currentTimeMillis() - start;
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return FetchResult.degraded(null, SOURCE_NAME, latency, "Failed to connect to resident index: " + e.getMessage(), 1, "N/A");
        }
    }

    public FetchResult<List<ResidentRecord>> getAllResidents(boolean bypassCache) {
        String cacheKey = "ALL_RESIDENTS";
        if (!bypassCache) {
            List<ResidentRecord> cached = listCache.get(cacheKey);
            if (cached != null) {
                return FetchResult.success(cached, SOURCE_NAME, 0, true, "N/A");
            }
        }

        long start = System.currentTimeMillis();
        List<ResidentRecord> allResidents = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        int page = 1;
        int pageSize = 25;
        boolean hasMore = true;
        int totalDeduplicated = 0;

        try {
            while (hasMore) {
                String url = baseUrl + "/residents?page=" + page + "&page_size=" + pageSize;
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(requestTimeout)
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    long latency = System.currentTimeMillis() - start;
                    return FetchResult.degraded(allResidents.isEmpty() ? null : allResidents,
                            SOURCE_NAME, latency,
                            "Failed on page " + page + " with HTTP " + response.statusCode(),
                            1, "N/A");
                }

                JsonValue jsonValue = JsonParser.parse(response.body());
                if (!(jsonValue instanceof JsonObject pageObj)) {
                    break;
                }

                hasMore = pageObj.getBoolean("has_more", false);
                JsonArray results = pageObj.getArray("results");
                if (results == null || results.isEmpty()) {
                    break;
                }

                for (JsonValue itemVal : results) {
                    if (itemVal instanceof JsonObject itemObj) {
                        ResidentRecord record = ResidentRecord.fromJson(itemObj);
                        if (record.id() != null && !record.id().isEmpty()) {
                            // Correct handling of duplicate-across-pages behavior
                            if (seenIds.add(record.id())) {
                                allResidents.add(record);
                                residentCache.put(record.id(), record);
                            } else {
                                totalDeduplicated++;
                            }
                        }
                    }
                }
                page++;
            }

            long latency = System.currentTimeMillis() - start;
            listCache.put(cacheKey, allResidents);
            return FetchResult.success(allResidents, SOURCE_NAME, latency, false, "N/A");
        } catch (IOException | InterruptedException e) {
            long latency = System.currentTimeMillis() - start;
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return FetchResult.degraded(allResidents.isEmpty() ? null : allResidents,
                    SOURCE_NAME, latency,
                    "Error during pagination at page " + page + ": " + e.getMessage(),
                    1, "N/A");
        }
    }

    public SourceHealth checkHealth() {
        long start = System.currentTimeMillis();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/health"))
                    .timeout(Duration.ofSeconds(2))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long latency = System.currentTimeMillis() - start;
            if (response.statusCode() == 200) {
                return SourceHealth.up(SOURCE_NAME, latency, false, "N/A");
            } else {
                return SourceHealth.degraded(SOURCE_NAME, latency, "Health check HTTP " + response.statusCode(), 1, "N/A");
            }
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            return SourceHealth.down(SOURCE_NAME, latency, "Health check connection error: " + e.getMessage(), 1, "N/A");
        }
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
