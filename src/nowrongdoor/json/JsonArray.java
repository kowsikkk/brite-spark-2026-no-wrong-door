package nowrongdoor.json;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class JsonArray extends JsonValue implements Iterable<JsonValue> {
    private final List<JsonValue> elements = new ArrayList<>();

    public JsonArray add(JsonValue value) {
        elements.add(value != null ? value : JsonNull.INSTANCE);
        return this;
    }

    public JsonArray add(String value) {
        return add(value != null ? new JsonString(value) : JsonNull.INSTANCE);
    }

    public JsonArray add(Number value) {
        return add(value != null ? new JsonNumber(value) : JsonNull.INSTANCE);
    }

    public JsonArray add(boolean value) {
        return add(JsonBoolean.of(value));
    }

    public JsonValue get(int index) {
        return elements.get(index);
    }

    public JsonObject getObject(int index) {
        JsonValue val = get(index);
        return (val instanceof JsonObject jo) ? jo : null;
    }

    public int size() {
        return elements.size();
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }

    public List<JsonValue> getElements() {
        return elements;
    }

    @Override
    public Iterator<JsonValue> iterator() {
        return elements.iterator();
    }

    @Override
    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        boolean first = true;
        for (JsonValue elem : elements) {
            if (!first) sb.append(',');
            first = false;
            sb.append(elem.toJson());
        }
        sb.append(']');
        return sb.toString();
    }

    @Override
    public String toPrettyJson(int indent) {
        if (elements.isEmpty()) return "[]";
        String outerIndent = "  ".repeat(indent);
        String innerIndent = "  ".repeat(indent + 1);
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        boolean first = true;
        for (JsonValue elem : elements) {
            if (!first) sb.append(",\n");
            first = false;
            sb.append(innerIndent).append(elem.toPrettyJson(indent + 1));
        }
        sb.append("\n").append(outerIndent).append("]");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof JsonArray other)) return false;
        return elements.equals(other.elements);
    }

    @Override
    public int hashCode() {
        return elements.hashCode();
    }
}
