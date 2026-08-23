package nowrongdoor.adapter;

import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.SourceHealth;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.resilience.CircuitBreaker;
import nowrongdoor.resilience.ExpiringCache;
import nowrongdoor.resilience.RetryPolicy;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class BenefitsRegisterAdapter {
    private static final String SOURCE_NAME = "benefits_register";

    private final String baseUrl;
    private final HttpClient httpClient;
    private final CircuitBreaker circuitBreaker;
    private final ExpiringCache<String, BenefitRecord> benefitCache;
    private final ExpiringCache<String, List<BenefitRecord>> listCache;
    private final RetryPolicy retryPolicy;
    private final Duration requestTimeout;

    public BenefitsRegisterAdapter(String baseUrl, Duration requestTimeout, long cacheTtlMillis, RetryPolicy retryPolicy, CircuitBreaker circuitBreaker) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.requestTimeout = requestTimeout;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.circuitBreaker = circuitBreaker != null ? circuitBreaker : new CircuitBreaker(SOURCE_NAME, 3, 15000, 1);
        this.benefitCache = new ExpiringCache<>(cacheTtlMillis);
        this.listCache = new ExpiringCache<>(cacheTtlMillis);
        this.retryPolicy = retryPolicy != null ? retryPolicy : RetryPolicy.defaultPolicy();
    }

    public BenefitsRegisterAdapter(String baseUrl) {
        this(baseUrl, Duration.ofSeconds(4), 60_000, RetryPolicy.defaultPolicy(), new CircuitBreaker(SOURCE_NAME, 3, 15000, 1));
    }

    public FetchResult<BenefitRecord> getBenefitByRef(String ref) {
        if (ref == null || ref.trim().isEmpty()) {
            return FetchResult.notFound(SOURCE_NAME, 0, circuitBreaker.getState().name());
        }

        BenefitRecord cached = benefitCache.get(ref);
        if (cached != null) {
            return FetchResult.success(cached, SOURCE_NAME, 0, true, circuitBreaker.getState().name());
        }

        if (!circuitBreaker.allowExecution()) {
            return FetchResult.circuitOpen(null, SOURCE_NAME, circuitBreaker.getState().name());
        }

        long start = System.currentTimeMillis();
        String url = baseUrl + "/records/" + ref.replace(" ", "%20");
        int attempt = 0;
        String lastError = null;

        while (attempt < retryPolicy.getMaxAttempts()) {
            attempt++;
            if (attempt > 1) {
                retryPolicy.pauseBeforeAttempt(attempt);
            }

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(requestTimeout)
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                long latency = System.currentTimeMillis() - start;

                if (response.statusCode() == 200) {
                    List<BenefitRecord> records = parseXmlRecords(response.body());
                    if (!records.isEmpty()) {
                        BenefitRecord record = records.get(0);
                        benefitCache.put(ref, record);
                        circuitBreaker.recordSuccess();
                        return FetchResult.success(record, SOURCE_NAME, latency, false, circuitBreaker.getState().name());
                    }
                    return FetchResult.degraded(null, SOURCE_NAME, latency, "Empty record in XML response", attempt, circuitBreaker.getState().name());
                } else if (response.statusCode() == 404) {
                    circuitBreaker.recordSuccess(); // 404 is a valid response, not a server failure
                    return FetchResult.notFound(SOURCE_NAME, latency, circuitBreaker.getState().name());
                } else {
                    lastError = "HTTP " + response.statusCode() + ": " + parseErrorMessage(response.body());
                    // 500 errors can be retried
                }
            } catch (Exception e) {
                lastError = "Connection error: " + e.getMessage();
            }
        }

        long latency = System.currentTimeMillis() - start;
        circuitBreaker.recordFailure();
        return FetchResult.degraded(null, SOURCE_NAME, latency, lastError + " (attempts: " + attempt + ")", attempt, circuitBreaker.getState().name());
    }

    public FetchResult<List<BenefitRecord>> getAllBenefits(boolean bypassCache) {
        String cacheKey = "ALL_BENEFITS";
        if (!bypassCache) {
            List<BenefitRecord> cached = listCache.get(cacheKey);
            if (cached != null) {
                return FetchResult.success(cached, SOURCE_NAME, 0, true, circuitBreaker.getState().name());
            }
        }

        if (!circuitBreaker.allowExecution()) {
            // Return cached stale data if available, else empty with circuit open
            List<BenefitRecord> stale = listCache.get(cacheKey);
            return FetchResult.circuitOpen(stale, SOURCE_NAME, circuitBreaker.getState().name());
        }

        long start = System.currentTimeMillis();
        String url = baseUrl + "/records";
        int attempt = 0;
        String lastError = null;

        while (attempt < retryPolicy.getMaxAttempts()) {
            attempt++;
            if (attempt > 1) {
                retryPolicy.pauseBeforeAttempt(attempt);
            }

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(requestTimeout)
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                long latency = System.currentTimeMillis() - start;

                if (response.statusCode() == 200) {
                    List<BenefitRecord> records = parseXmlRecords(response.body());
                    listCache.put(cacheKey, records);
                    for (BenefitRecord r : records) {
                        if (r.ref() != null && !r.ref().isEmpty()) {
                            benefitCache.put(r.ref(), r);
                        }
                    }
                    circuitBreaker.recordSuccess();
                    return FetchResult.success(records, SOURCE_NAME, latency, false, circuitBreaker.getState().name());
                } else {
                    lastError = "HTTP " + response.statusCode() + ": " + parseErrorMessage(response.body());
                }
            } catch (Exception e) {
                lastError = "Connection error: " + e.getMessage();
            }
        }

        long latency = System.currentTimeMillis() - start;
        circuitBreaker.recordFailure();
        List<BenefitRecord> stale = listCache.get(cacheKey);
        return FetchResult.degraded(stale, SOURCE_NAME, latency, lastError + " (attempts: " + attempt + ")", attempt, circuitBreaker.getState().name());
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
                return SourceHealth.up(SOURCE_NAME, latency, false, circuitBreaker.getState().name());
            } else {
                return SourceHealth.degraded(SOURCE_NAME, latency, "Health check HTTP " + response.statusCode(), 1, circuitBreaker.getState().name());
            }
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            return SourceHealth.down(SOURCE_NAME, latency, "Health check connection error: " + e.getMessage(), 1, circuitBreaker.getState().name());
        }
    }

    public List<BenefitRecord> parseXmlRecords(String xml) {
        List<BenefitRecord> records = new ArrayList<>();
        if (xml == null || xml.trim().isEmpty()) return records;

        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xml)));

            NodeList recordNodes = doc.getElementsByTagName("Record");
            for (int i = 0; i < recordNodes.getLength(); i++) {
                Node node = recordNodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    String ref = getElementText(element, "Ref");
                    String name = getElementText(element, "Name");
                    String born = getElementText(element, "Born");
                    String addr = getElementText(element, "Addr");
                    String town = getElementText(element, "Town");
                    String benefitCode = getElementText(element, "BenefitCode");
                    String reviewDue = getElementText(element, "ReviewDue");

                    records.add(new BenefitRecord(ref, name, born, addr, town, benefitCode, reviewDue));
                }
            }
        } catch (Exception e) {
            // Silently fall back to empty or partial records
        }
        return records;
    }

    private String parseErrorMessage(String xml) {
        if (xml == null || xml.trim().isEmpty()) return "Unknown error";
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xml)));
            String message = getElementText(doc.getDocumentElement(), "Message");
            String code = getElementText(doc.getDocumentElement(), "Code");
            if (!message.isEmpty()) {
                return (code.isEmpty() ? "" : code + ": ") + message;
            }
        } catch (Exception ignored) {
        }
        return xml.trim();
    }

    private String getElementText(Element parent, String tagName) {
        NodeList nl = parent.getElementsByTagName(tagName);
        if (nl.getLength() > 0 && nl.item(0).getFirstChild() != null) {
            return nl.item(0).getFirstChild().getNodeValue().trim();
        }
        return "";
    }

    public CircuitBreaker getCircuitBreaker() {
        return circuitBreaker;
    }

    public String getBaseUrl() {
        return baseUrl;
    }
}
