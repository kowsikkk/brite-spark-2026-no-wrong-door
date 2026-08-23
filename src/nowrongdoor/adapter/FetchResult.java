package nowrongdoor.adapter;

import nowrongdoor.model.SourceHealth;
import nowrongdoor.model.SourceStatus;

public record FetchResult<T>(
    T data,
    SourceHealth health
) {
    public static <T> FetchResult<T> success(T data, String sourceName, long latencyMs, boolean cached, String circuitBreakerState) {
        return new FetchResult<>(data, SourceHealth.up(sourceName, latencyMs, cached, circuitBreakerState));
    }

    public static <T> FetchResult<T> degraded(T fallbackData, String sourceName, long latencyMs, String error, int attempts, String circuitBreakerState) {
        return new FetchResult<>(fallbackData, SourceHealth.degraded(sourceName, latencyMs, error, attempts, circuitBreakerState));
    }

    public static <T> FetchResult<T> circuitOpen(T fallbackData, String sourceName, String circuitBreakerState) {
        return new FetchResult<>(fallbackData, SourceHealth.circuitOpen(sourceName, circuitBreakerState));
    }

    public static <T> FetchResult<T> notFound(String sourceName, long latencyMs, String circuitBreakerState) {
        return new FetchResult<>(null, new SourceHealth(sourceName, SourceStatus.NOT_FOUND, latencyMs, false, circuitBreakerState, "Record not found in upstream source", 1));
    }

    public boolean isSuccessful() {
        return health != null && health.status() == SourceStatus.UP && data != null;
    }
}
