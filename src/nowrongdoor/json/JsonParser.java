package nowrongdoor.json;

public final class JsonParser {
    private final String src;
    private final int len;
    private int pos;

    private JsonParser(String src) {
        this.src = src != null ? src : "";
        this.len = this.src.length();
        this.pos = 0;
    }

    public static JsonValue parse(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("JSON input is empty or null");
        }
        JsonParser parser = new JsonParser(json);
        parser.skipWhitespace();
        JsonValue value = parser.parseValue();
        parser.skipWhitespace();
        if (parser.pos < parser.len) {
            throw new IllegalArgumentException("Unexpected trailing characters at pos " + parser.pos + ": " + parser.src.substring(parser.pos));
        }
        return value;
    }

    private JsonValue parseValue() {
        skipWhitespace();
        if (pos >= len) {
            throw new IllegalArgumentException("Unexpected end of JSON input");
        }
        char c = src.charAt(pos);
        if (c == '{') {
            return parseObject();
        } else if (c == '[') {
            return parseArray();
        } else if (c == '"') {
            return new JsonString(parseString());
        } else if (c == 't' || c == 'f') {
            return parseBoolean();
        } else if (c == 'n') {
            return parseNull();
        } else if (c == '-' || (c >= '0' && c <= '9')) {
            return parseNumber();
        } else {
            throw new IllegalArgumentException("Unexpected character '" + c + "' at position " + pos);
        }
    }

    private JsonObject parseObject() {
        expect('{');
        JsonObject obj = new JsonObject();
        skipWhitespace();
        if (peek('}')) {
            pos++;
            return obj;
        }

        while (true) {
            skipWhitespace();
            if (pos >= len || src.charAt(pos) != '"') {
                throw new IllegalArgumentException("Expected string key in object at position " + pos);
            }
            String key = parseString();
            skipWhitespace();
            expect(':');
            JsonValue val = parseValue();
            obj.put(key, val);

            skipWhitespace();
            if (peek('}')) {
                pos++;
                break;
            }
            expect(',');
        }
        return obj;
    }

    private JsonArray parseArray() {
        expect('[');
        JsonArray arr = new JsonArray();
        skipWhitespace();
        if (peek(']')) {
            pos++;
            return arr;
        }

        while (true) {
            JsonValue val = parseValue();
            arr.add(val);
            skipWhitespace();
            if (peek(']')) {
                pos++;
                break;
            }
            expect(',');
        }
        return arr;
    }

    private String parseString() {
        expect('"');
        StringBuilder sb = new StringBuilder();
        while (pos < len) {
            char c = src.charAt(pos++);
            if (c == '"') {
                return sb.toString();
            }
            if (c == '\\') {
                if (pos >= len) {
                    throw new IllegalArgumentException("Unterminated escape sequence at position " + pos);
                }
                char esc = src.charAt(pos++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (pos + 4 > len) {
                            throw new IllegalArgumentException("Invalid unicode escape sequence at position " + pos);
                        }
                        String hex = src.substring(pos, pos + 4);
                        pos += 4;
                        sb.append((char) Integer.parseInt(hex, 16));
                    }
                    default -> throw new IllegalArgumentException("Invalid escape character '\\" + esc + "' at position " + (pos - 1));
                }
            } else {
                sb.append(c);
            }
        }
        throw new IllegalArgumentException("Unterminated string literal");
    }

    private JsonBoolean parseBoolean() {
        if (src.startsWith("true", pos)) {
            pos += 4;
            return JsonBoolean.TRUE;
        } else if (src.startsWith("false", pos)) {
            pos += 5;
            return JsonBoolean.FALSE;
        }
        throw new IllegalArgumentException("Expected boolean at position " + pos);
    }

    private JsonNull parseNull() {
        if (src.startsWith("null", pos)) {
            pos += 4;
            return JsonNull.INSTANCE;
        }
        throw new IllegalArgumentException("Expected null at position " + pos);
    }

    private JsonNumber parseNumber() {
        int start = pos;
        if (src.charAt(pos) == '-') {
            pos++;
        }
        while (pos < len && Character.isDigit(src.charAt(pos))) {
            pos++;
        }
        boolean isFloating = false;
        if (pos < len && src.charAt(pos) == '.') {
            isFloating = true;
            pos++;
            while (pos < len && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }
        if (pos < len && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
            isFloating = true;
            pos++;
            if (pos < len && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                pos++;
            }
            while (pos < len && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        String numStr = src.substring(start, pos);
        try {
            if (isFloating) {
                return new JsonNumber(Double.parseDouble(numStr));
            } else {
                long val = Long.parseLong(numStr);
                if (val >= Integer.MIN_VALUE && val <= Integer.MAX_VALUE) {
                    return new JsonNumber((int) val);
                }
                return new JsonNumber(val);
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number format '" + numStr + "' at position " + start, e);
        }
    }

    private void skipWhitespace() {
        while (pos < len) {
            char c = src.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                break;
            }
        }
    }

    private boolean peek(char expected) {
        return pos < len && src.charAt(pos) == expected;
    }

    private void expect(char expected) {
        if (pos >= len || src.charAt(pos) != expected) {
            char actual = pos < len ? src.charAt(pos) : '\0';
            throw new IllegalArgumentException("Expected '" + expected + "' but got '" + actual + "' at position " + pos);
        }
        pos++;
    }
}
