package nowrongdoor.json;

public final class JsonNumber extends JsonValue {
    private final Number value;

    public JsonNumber(Number value) {
        if (value == null) {
            throw new IllegalArgumentException("Number value cannot be null");
        }
        this.value = value;
    }

    public Number getValue() {
        return value;
    }

    public int intValue() {
        return value.intValue();
    }

    public long longValue() {
        return value.longValue();
    }

    public double doubleValue() {
        return value.doubleValue();
    }

    @Override
    public String toJson() {
        return value.toString();
    }

    @Override
    public String toPrettyJson(int indent) {
        return toJson();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof JsonNumber other)) return false;
        return value.equals(other.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
