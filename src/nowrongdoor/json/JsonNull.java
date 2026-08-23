package nowrongdoor.json;

public final class JsonNull extends JsonValue {
    public static final JsonNull INSTANCE = new JsonNull();

    private JsonNull() {}

    @Override
    public String toJson() {
        return "null";
    }

    @Override
    public String toPrettyJson(int indent) {
        return "null";
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof JsonNull;
    }

    @Override
    public int hashCode() {
        return 0;
    }
}
