package nowrongdoor.model;

import nowrongdoor.json.JsonObject;

public record ResidentRecord(
    String id,
    String firstName,
    String lastName,
    String dateOfBirth,
    String addressLine,
    String city,
    String phone,
    String programStatus,
    String lastContact
) {
    public static ResidentRecord fromJson(JsonObject obj) {
        if (obj == null) return null;
        return new ResidentRecord(
            obj.getString("id", ""),
            obj.getString("first_name", ""),
            obj.getString("last_name", ""),
            obj.getString("date_of_birth", ""),
            obj.getString("address_line", ""),
            obj.getString("city", ""),
            obj.getString("phone", ""),
            obj.getString("program_status", ""),
            obj.getString("last_contact", "")
        );
    }

    public JsonObject toJsonObject() {
        JsonObject obj = new JsonObject();
        obj.put("id", id != null ? id : "");
        obj.put("first_name", firstName != null ? firstName : "");
        obj.put("last_name", lastName != null ? lastName : "");
        obj.put("date_of_birth", dateOfBirth != null ? dateOfBirth : "");
        obj.put("address_line", addressLine != null ? addressLine : "");
        obj.put("city", city != null ? city : "");
        obj.put("phone", phone != null ? phone : "");
        obj.put("program_status", programStatus != null ? programStatus : "");
        obj.put("last_contact", lastContact != null ? lastContact : "");
        return obj;
    }
}
