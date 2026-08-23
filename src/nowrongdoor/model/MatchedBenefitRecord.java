package nowrongdoor.model;

import nowrongdoor.json.JsonObject;

public record MatchedBenefitRecord(
    BenefitRecord benefit,
    MatchMetadata matchMetadata
) {
    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        if (benefit != null) {
            obj.put("ref", benefit.ref());
            obj.put("benefit_code", benefit.benefitCode());
            obj.put("review_due", benefit.reviewDue());
            obj.put("source_registered_name", benefit.name());
            obj.put("source_registered_dob", benefit.born());
            obj.put("source_registered_address", benefit.addr() + (benefit.town().isEmpty() ? "" : ", " + benefit.town()));
        }
        if (matchMetadata != null) {
            obj.put("match_metadata", matchMetadata.toJsonObject());
        }
        return obj;
    }
}
