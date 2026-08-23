package nowrongdoor.matching;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Normalizer {
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");
    private static final Pattern PUNCTUATION = Pattern.compile("[.,#\\-_/]");

    private Normalizer() {}

    public static String normalizeName(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.isEmpty()) return "";

        // If in "LASTNAME, Firstname" format
        if (s.contains(",")) {
            String[] parts = s.split(",", 2);
            String last = parts[0].trim();
            String first = parts.length > 1 ? parts[1].trim() : "";
            s = first + " " + last;
        }

        s = s.toLowerCase(Locale.ROOT);
        s = PUNCTUATION.matcher(s).replaceAll(" ");
        s = MULTI_SPACE.matcher(s).replaceAll(" ").trim();
        return s;
    }

    public static String normalizeDob(String raw) {
        if (raw == null) return "";
        return raw.trim();
    }

    public static String normalizeAddress(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).trim();
        if (s.isEmpty()) return "";

        // Standardize punctuation
        s = PUNCTUATION.matcher(s).replaceAll(" ");

        // Expand common street suffix abbreviations
        s = replaceWord(s, "st", "street");
        s = replaceWord(s, "rd", "road");
        s = replaceWord(s, "dr", "drive");
        s = replaceWord(s, "ave", "avenue");
        s = replaceWord(s, "av", "avenue");
        s = replaceWord(s, "ln", "lane");
        s = replaceWord(s, "ct", "court");
        s = replaceWord(s, "blvd", "boulevard");
        s = replaceWord(s, "pl", "place");
        s = replaceWord(s, "hwy", "highway");
        s = replaceWord(s, "pkwy", "parkway");
        s = replaceWord(s, "terr", "terrace");
        s = replaceWord(s, "way", "way");

        s = MULTI_SPACE.matcher(s).replaceAll(" ").trim();
        return s;
    }

    public static String normalizeTown(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).trim();
        s = PUNCTUATION.matcher(s).replaceAll(" ");
        s = MULTI_SPACE.matcher(s).replaceAll(" ").trim();
        return s;
    }

    private static String replaceWord(String input, String target, String replacement) {
        // Regex word boundary replace
        return input.replaceAll("\\b" + Pattern.quote(target) + "\\b", replacement);
    }
}
