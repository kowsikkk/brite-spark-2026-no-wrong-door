package nowrongdoor.test;

import nowrongdoor.matching.Normalizer;

public class NormalizerTest {
    public static void run() {
        System.out.println("[TEST] Running NormalizerTest...");

        // Name normalization
        assertEquals("ashley kessler", Normalizer.normalizeName("KESSLER, Ashley"));
        assertEquals("john doe", Normalizer.normalizeName("  John   Doe "));
        assertEquals("maria delgado", Normalizer.normalizeName("DELGADO, Maria"));
        assertEquals("donna eastwood", Normalizer.normalizeName("EASTWOOD, Donna"));

        // Address normalization
        assertEquals("203 hazel street", Normalizer.normalizeAddress("203 Hazel St"));
        assertEquals("203 hazel street", Normalizer.normalizeAddress("203 Hazel St."));
        assertEquals("203 hazel street", Normalizer.normalizeAddress("203 Hazel Street"));
        assertEquals("118 cedar avenue", Normalizer.normalizeAddress("118 Cedar Ave"));
        assertEquals("118 cedar avenue", Normalizer.normalizeAddress("118 Cedar Avenue"));
        assertEquals("137 poplar road", Normalizer.normalizeAddress("137 Poplar Rd"));
        assertEquals("137 poplar road", Normalizer.normalizeAddress("137 Poplar Road"));
        assertEquals("261 sycamore drive", Normalizer.normalizeAddress("261 Sycamore Dr"));

        // Town normalization
        assertEquals("calder central", Normalizer.normalizeTown("Calder Central"));
        assertEquals("ash hill", Normalizer.normalizeTown("  Ash Hill  "));

        System.out.println("  ✓ NormalizerTest passed all assertions.");
    }

    private static void assertEquals(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected '" + expected + "' but got '" + actual + "'");
        }
    }
}
