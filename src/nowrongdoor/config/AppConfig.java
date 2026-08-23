package nowrongdoor.config;

import java.time.Duration;

public class AppConfig {
    private final int serverPort;
    private final String restServiceUrl;
    private final String xmlServiceUrl;
    private final Duration requestTimeout;
    private final long cacheTtlMillis;
    private final int circuitBreakerThreshold;
    private final long circuitBreakerResetTimeoutMillis;
    private final int maxRetryAttempts;

    public AppConfig(int serverPort, String restServiceUrl, String xmlServiceUrl,
                     Duration requestTimeout, long cacheTtlMillis,
                     int circuitBreakerThreshold, long circuitBreakerResetTimeoutMillis,
                     int maxRetryAttempts) {
        this.serverPort = serverPort;
        this.restServiceUrl = restServiceUrl;
        this.xmlServiceUrl = xmlServiceUrl;
        this.requestTimeout = requestTimeout;
        this.cacheTtlMillis = cacheTtlMillis;
        this.circuitBreakerThreshold = circuitBreakerThreshold;
        this.circuitBreakerResetTimeoutMillis = circuitBreakerResetTimeoutMillis;
        this.maxRetryAttempts = maxRetryAttempts;
    }

    public static AppConfig fromArgsAndEnv(String[] args) {
        int port = getEnvInt("SERVER_PORT", 8080);
        String restUrl = getEnv("REST_SERVICE_URL", "http://127.0.0.1:8081");
        String xmlUrl = getEnv("XML_SERVICE_URL", "http://127.0.0.1:8082");
        int ttlSeconds = getEnvInt("CACHE_TTL_SECONDS", 60);
        int cbThreshold = getEnvInt("CB_THRESHOLD", 3);
        long cbResetMs = getEnvLong("CB_RESET_MS", 15000);
        int retries = getEnvInt("MAX_RETRIES", 3);

        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if ("--port".equals(args[i]) && i + 1 < args.length) {
                    port = Integer.parseInt(args[++i]);
                } else if ("--rest-url".equals(args[i]) && i + 1 < args.length) {
                    restUrl = args[++i];
                } else if ("--xml-url".equals(args[i]) && i + 1 < args.length) {
                    xmlUrl = args[++i];
                } else if ("--cache-ttl".equals(args[i]) && i + 1 < args.length) {
                    ttlSeconds = Integer.parseInt(args[++i]);
                }
            }
        }

        return new AppConfig(
                port,
                restUrl,
                xmlUrl,
                Duration.ofSeconds(4),
                ttlSeconds * 1000L,
                cbThreshold,
                cbResetMs,
                retries
        );
    }

    private static String getEnv(String key, String defaultValue) {
        String val = System.getenv(key);
        return (val != null && !val.trim().isEmpty()) ? val.trim() : defaultValue;
    }

    private static int getEnvInt(String key, int defaultValue) {
        String val = System.getenv(key);
        if (val != null && !val.trim().isEmpty()) {
            try {
                return Integer.parseInt(val.trim());
            } catch (NumberFormatException ignored) {}
        }
        return defaultValue;
    }

    private static long getEnvLong(String key, long defaultValue) {
        String val = System.getenv(key);
        if (val != null && !val.trim().isEmpty()) {
            try {
                return Long.parseLong(val.trim());
            } catch (NumberFormatException ignored) {}
        }
        return defaultValue;
    }

    public int getServerPort() { return serverPort; }
    public String getRestServiceUrl() { return restServiceUrl; }
    public String getXmlServiceUrl() { return xmlServiceUrl; }
    public Duration getRequestTimeout() { return requestTimeout; }
    public long getCacheTtlMillis() { return cacheTtlMillis; }
    public int getCircuitBreakerThreshold() { return circuitBreakerThreshold; }
    public long getCircuitBreakerResetTimeoutMillis() { return circuitBreakerResetTimeoutMillis; }
    public int getMaxRetryAttempts() { return maxRetryAttempts; }
}
