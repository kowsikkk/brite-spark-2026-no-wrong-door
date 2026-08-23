package nowrongdoor.json;

public final class JsonUtils {
    private JsonUtils() {}

    public static JsonObject parseObject(String json) {
        JsonValue val = JsonParser.parse(json);
        if (!(val instanceof JsonObject jo)) {
            throw new IllegalArgumentException("Expected JSON object but got " + (val == null ? "null" : val.getClass().getSimpleName()));
        }
        return jo;
    }

    public static JsonArray parseArray(String json) {
        JsonValue val = JsonParser.parse(json);
        if (!(val instanceof JsonArray ja)) {
            throw new IllegalArgumentException("Expected JSON array but got " + (val == null ? "null" : val.getClass().getSimpleName()));
        }
        return ja;
    }

    public static String escape(String s) {
        return JsonString.escapeString(s);
    }
}
