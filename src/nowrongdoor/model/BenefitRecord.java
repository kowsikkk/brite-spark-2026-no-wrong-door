package nowrongdoor.model;

import nowrongdoor.json.JsonObject;

public record BenefitRecord(
    String ref,
    String name,
    String born,
    String addr,
    String town,
    String benefitCode,
    String reviewDue
) {
    public static BenefitRecord fromJson(JsonObject obj) {
        if (obj == null) return null;
        return new BenefitRecord(
            obj.getString("ref", ""),
            obj.getString("name", ""),
            obj.getString("born", ""),
            obj.getString("addr", ""),
            obj.getString("town", ""),
            obj.getString("benefit_code", ""),
            obj.getString("review_due", "")
        );
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        obj.put("ref", ref != null ? ref : "");
        obj.put("name", name != null ? name : "");
        obj.put("born", born != null ? born : "");
        obj.put("addr", addr != null ? addr : "");
        obj.put("town", town != null ? town : "");
        obj.put("benefit_code", benefitCode != null ? benefitCode : "");
        obj.put("review_due", reviewDue != null ? reviewDue : "");
        return obj;
    }
}
