package nowrongdoor.test;

public class TestRunner {
    public static void main(String[] args) {
        System.out.println("===================================================================");
        System.out.println("       No Wrong Door — Automated Test Suite");
        System.out.println("===================================================================");

        long start = System.currentTimeMillis();
        int passed = 0;
        int failed = 0;

        try {
            NormalizerTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ NormalizerTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            IdentityMatcherTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ IdentityMatcherTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            DeduplicationTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ DeduplicationTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            CircuitBreakerTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ CircuitBreakerTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            ExpiringCacheTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ ExpiringCacheTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            JsonParserTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ JsonParserTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            DegradationPolicyTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ DegradationPolicyTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        try {
            IntegrationTest.run();
            passed++;
        } catch (Throwable t) {
            failed++;
            System.err.println("  ✗ IntegrationTest FAILED: " + t.getMessage());
            t.printStackTrace();
        }

        long duration = System.currentTimeMillis() - start;
        System.out.println("===================================================================");
        System.out.println("  Test Summary: " + passed + " passed, " + failed + " failed in " + duration + "ms");
        System.out.println("===================================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }
}
