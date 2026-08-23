package nowrongdoor.json;

public abstract class JsonValue {
    public boolean isObject() { return this instanceof JsonObject; }
    public boolean isArray() { return this instanceof JsonArray; }
    public boolean isString() { return this instanceof JsonString; }
    public boolean isNumber() { return this instanceof JsonNumber; }
    public boolean isBoolean() { return this instanceof JsonBoolean; }
    public boolean isNull() { return this instanceof JsonNull; }

    public JsonObject asObject() { return (JsonObject) this; }
    public JsonArray asArray() { return (JsonArray) this; }
    public String asString() { return ((JsonString) this).getValue(); }
    public Number asNumber() { return ((JsonNumber) this).getValue(); }
    public boolean asBoolean() { return ((JsonBoolean) this).getValue(); }

    public abstract String toJson();
    public abstract String toPrettyJson(int indent);

    @Override
    public String toString() {
        return toJson();
    }
}
