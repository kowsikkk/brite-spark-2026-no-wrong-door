package nowrongdoor.model;

import nowrongdoor.json.JsonObject;

import java.util.Collections;
import java.util.Map;

public record SystemStatus(
    boolean unifiedViewComplete,
    boolean degraded,
    String degradationSummary,
    Map<String, SourceHealth> sources
) {
    public SystemStatus {
        if (sources == null) {
            sources = Collections.emptyMap();
        }
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        obj.put("unified_view_complete", unifiedViewComplete);
        obj.put("degraded", degraded);
        if (degradationSummary != null && !degradationSummary.isEmpty()) {
            obj.put("degradation_summary", degradationSummary);
        }
        JsonObject sourcesObj = new JsonObject();
        for (Map.Entry<String, SourceHealth> entry : sources.entrySet()) {
            sourcesObj.put(entry.getKey(), entry.getValue().toJsonObject());
        }
        obj.put("sources", sourcesObj);
        return obj;
    }
}
