package nowrongdoor.model;

import nowrongdoor.json.JsonObject;

public record SourceHealth(
    String sourceName,
    SourceStatus status,
    long latencyMs,
    boolean cached,
    String circuitBreakerState,
    String error,
    int attempts
) {
    public static SourceHealth up(String sourceName, long latencyMs, boolean cached, String circuitBreakerState) {
        return new SourceHealth(sourceName, SourceStatus.UP, latencyMs, cached, circuitBreakerState, null, 1);
    }

    public static SourceHealth degraded(String sourceName, long latencyMs, String error, int attempts, String circuitBreakerState) {
        return new SourceHealth(sourceName, SourceStatus.DEGRADED, latencyMs, false, circuitBreakerState, error, attempts);
    }

    public static SourceHealth circuitOpen(String sourceName, String circuitBreakerState) {
        return new SourceHealth(sourceName, SourceStatus.CIRCUIT_OPEN, 0, false, circuitBreakerState, "Circuit breaker is OPEN. Upstream calls suspended to avoid cascading failure.", 0);
    }

    public static SourceHealth down(String sourceName, long latencyMs, String error, int attempts, String circuitBreakerState) {
        return new SourceHealth(sourceName, SourceStatus.DOWN, latencyMs, false, circuitBreakerState, error, attempts);
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        obj.put("source_name", sourceName);
        obj.put("status", status != null ? status.name() : SourceStatus.UNKNOWN.name());
        obj.put("latency_ms", latencyMs);
        obj.put("cached", cached);
        if (circuitBreakerState != null) {
            obj.put("circuit_breaker_state", circuitBreakerState);
        }
        if (error != null) {
            obj.put("error", error);
        }
        obj.put("attempts", attempts);
        return obj;
    }
}
