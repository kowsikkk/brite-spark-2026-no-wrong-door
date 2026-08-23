package nowrongdoor.test;

import nowrongdoor.json.JsonArray;
import nowrongdoor.json.JsonObject;
import nowrongdoor.json.JsonParser;
import nowrongdoor.json.JsonValue;

public class JsonParserTest {
    public static void run() {
        System.out.println("[TEST] Running JsonParserTest...");

        String json = """
        {
          "id": "R-10001",
          "name": "Ashley Kessler",
          "age": 42,
          "active": true,
          "score": 98.5,
          "notes": null,
          "tags": ["resident", "tier-1"],
          "address": {
            "street": "203 \\"Hazel\\" St\\nSuite 4",
            "city": "Calder Central"
          }
        }
        """;

        JsonValue val = JsonParser.parse(json);
        if (!(val instanceof JsonObject jo)) {
            throw new AssertionError("Parsed root must be JsonObject");
        }

        if (!"R-10001".equals(jo.getString("id"))) throw new AssertionError("id mismatch");
        if (!"Ashley Kessler".equals(jo.getString("name"))) throw new AssertionError("name mismatch");
        if (jo.getInt("age", 0) != 42) throw new AssertionError("age mismatch");
        if (!jo.getBoolean("active", false)) throw new AssertionError("active mismatch");
        if (Math.abs(jo.getDouble("score", 0.0) - 98.5) > 0.001) throw new AssertionError("score mismatch");
        if (jo.get("notes") == null || !jo.get("notes").isNull()) throw new AssertionError("notes should be JsonNull");

        JsonArray tags = jo.getArray("tags");
        if (tags.size() != 2 || !"resident".equals(tags.get(0).asString()) || !"tier-1".equals(tags.get(1).asString())) {
            throw new AssertionError("tags array mismatch");
        }

        JsonObject addr = jo.getObject("address");
        if (!"Calder Central".equals(addr.getString("city"))) throw new AssertionError("city mismatch");
        if (!addr.getString("street").contains("203 \"Hazel\" St\nSuite 4")) throw new AssertionError("escaped string mismatch");

        System.out.println("  ✓ JsonParserTest passed all assertions.");
    }
}
