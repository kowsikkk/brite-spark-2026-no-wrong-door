package nowrongdoor.json;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class JsonObject extends JsonValue {
    private final Map<String, JsonValue> members = new LinkedHashMap<>();

    public JsonObject put(String key, JsonValue value) {
        members.put(key, value != null ? value : JsonNull.INSTANCE);
        return this;
    }

    public JsonObject put(String key, String value) {
        return put(key, value != null ? new JsonString(value) : JsonNull.INSTANCE);
    }

    public JsonObject put(String key, Number value) {
        return put(key, value != null ? new JsonNumber(value) : JsonNull.INSTANCE);
    }

    public JsonObject put(String key, boolean value) {
        return put(key, JsonBoolean.of(value));
    }

    public JsonObject putNull(String key) {
        members.put(key, JsonNull.INSTANCE);
        return this;
    }

    public JsonValue get(String key) {
        return members.get(key);
    }

    public String getString(String key, String defaultValue) {
        JsonValue val = get(key);
        return (val instanceof JsonString js) ? js.getValue() : defaultValue;
    }

    public String getString(String key) {
        return getString(key, null);
    }

    public int getInt(String key, int defaultValue) {
        JsonValue val = get(key);
        return (val instanceof JsonNumber jn) ? jn.intValue() : defaultValue;
    }

    public long getLong(String key, long defaultValue) {
        JsonValue val = get(key);
        return (val instanceof JsonNumber jn) ? jn.longValue() : defaultValue;
    }

    public double getDouble(String key, double defaultValue) {
        JsonValue val = get(key);
        return (val instanceof JsonNumber jn) ? jn.doubleValue() : defaultValue;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        JsonValue val = get(key);
        return (val instanceof JsonBoolean jb) ? jb.getValue() : defaultValue;
    }

    public JsonObject getObject(String key) {
        JsonValue val = get(key);
        return (val instanceof JsonObject jo) ? jo : null;
    }

    public JsonArray getArray(String key) {
        JsonValue val = get(key);
        return (val instanceof JsonArray ja) ? ja : null;
    }

    public boolean has(String key) {
        return members.containsKey(key);
    }

    public Set<String> keySet() {
        return members.keySet();
    }

    public Map<String, JsonValue> getMembers() {
        return members;
    }

    public int size() {
        return members.size();
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }

    @Override
    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        boolean first = true;
        for (Map.Entry<String, JsonValue> entry : members.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append(JsonString.escapeString(entry.getKey())).append(':').append(entry.getValue().toJson());
        }
        sb.append('}');
        return sb.toString();
    }

    @Override
    public String toPrettyJson(int indent) {
        if (members.isEmpty()) return "{}";
        String outerIndent = "  ".repeat(indent);
        String innerIndent = "  ".repeat(indent + 1);
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        boolean first = true;
        for (Map.Entry<String, JsonValue> entry : members.entrySet()) {
            if (!first) sb.append(",\n");
            first = false;
            sb.append(innerIndent)
              .append(JsonString.escapeString(entry.getKey()))
              .append(": ")
              .append(entry.getValue().toPrettyJson(indent + 1));
        }
        sb.append("\n").append(outerIndent).append("}");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof JsonObject other)) return false;
        return members.equals(other.members);
    }

    @Override
    public int hashCode() {
        return members.hashCode();
    }
}
