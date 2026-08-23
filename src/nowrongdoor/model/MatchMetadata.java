package nowrongdoor.model;

import nowrongdoor.json.JsonArray;
import nowrongdoor.json.JsonObject;

import java.util.ArrayList;
import java.util.List;

public record MatchMetadata(
    double confidenceScore,
    MatchTier confidenceTier,
    List<String> matchReasons
) {
    public MatchMetadata {
        if (matchReasons == null) {
            matchReasons = List.of();
        }
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        obj.put("confidence_score", confidenceScore);
        obj.put("confidence_tier", confidenceTier != null ? confidenceTier.name() : MatchTier.UNCERTAIN.name());
        obj.put("tier_description", confidenceTier != null ? confidenceTier.getDescription() : "");
        
        JsonArray reasons = new JsonArray();
        for (String reason : matchReasons) {
            reasons.add(reason);
        }
        obj.put("match_reasons", reasons);
        return obj;
    }
}
