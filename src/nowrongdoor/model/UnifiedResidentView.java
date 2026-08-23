package nowrongdoor.model;

import nowrongdoor.json.JsonArray;
import nowrongdoor.json.JsonObject;

import java.util.Collections;
import java.util.List;

public record UnifiedResidentView(
    ResidentRecord resident,
    List<MatchedBenefitRecord> benefits,
    List<MatchedBenefitRecord> unconfirmedBenefits,
    SystemStatus systemStatus
) {
    public UnifiedResidentView {
        if (benefits == null) benefits = Collections.emptyList();
        if (unconfirmedBenefits == null) unconfirmedBenefits = Collections.emptyList();
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        if (resident != null) {
            obj.put("resident", resident.toJsonObject());
        } else {
            obj.putNull("resident");
        }

        JsonArray benefitsArray = new JsonArray();
        for (MatchedBenefitRecord mbr : benefits) {
            benefitsArray.add(mbr.toJsonObject());
        }
        obj.put("benefits", benefitsArray);

        if (!unconfirmedBenefits.isEmpty()) {
            JsonArray unconfirmedArray = new JsonArray();
            for (MatchedBenefitRecord mbr : unconfirmedBenefits) {
                unconfirmedArray.add(mbr.toJsonObject());
            }
            obj.put("unconfirmed_matches", unconfirmedArray);
        }

        if (systemStatus != null) {
            obj.put("system_status", systemStatus.toJsonObject());
        }

        return obj;
    }
}
