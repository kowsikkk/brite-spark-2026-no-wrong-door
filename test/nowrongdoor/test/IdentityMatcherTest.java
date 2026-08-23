package nowrongdoor.test;

import nowrongdoor.matching.IdentityMatcher;
import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.MatchTier;
import nowrongdoor.model.MatchedBenefitRecord;
import nowrongdoor.model.ResidentRecord;

public class IdentityMatcherTest {
    public static void run() {
        System.out.println("[TEST] Running IdentityMatcherTest...");
        IdentityMatcher matcher = new IdentityMatcher();

        // 1. Exact match (Ashley Kessler)
        ResidentRecord r1 = new ResidentRecord("R-10001", "Ashley", "Kessler", "1983-01-23", "203 Hazel St", "Calder Central", "555-346-7907", "Active", "2025-04-18");
        BenefitRecord b1 = new BenefitRecord("CA/2016/4001", "KESSLER, Ashley", "1983-01-23", "203 Hazel Street", "Calder Central", "HSP-A", "2026-06-19");

        MatchedBenefitRecord match1 = matcher.evaluateMatch(r1, b1);
        if (match1.matchMetadata().confidenceScore() < 0.95 || match1.matchMetadata().confidenceTier() != MatchTier.EXACT) {
            throw new AssertionError("Expected EXACT match with score >= 0.95, got: " + match1.matchMetadata().confidenceScore() + " (" + match1.matchMetadata().confidenceTier() + ")");
        }

        // 2. Mismatched DOB (Should decline match with 0 score)
        BenefitRecord bDiffDob = new BenefitRecord("CA/2016/9999", "KESSLER, Ashley", "1990-05-12", "203 Hazel Street", "Calder Central", "HSP-A", "2026-06-19");
        MatchedBenefitRecord matchDiffDob = matcher.evaluateMatch(r1, bDiffDob);
        if (matchDiffDob.matchMetadata().confidenceScore() != 0.0 || matchDiffDob.matchMetadata().confidenceTier() != MatchTier.UNCERTAIN) {
            throw new AssertionError("Expected UNCERTAIN match for mismatched DOB, got: " + matchDiffDob.matchMetadata().confidenceScore());
        }

        // 3. Different person entirely
        ResidentRecord r2 = new ResidentRecord("R-10394", "Paul", "Quill", "1955-06-10", "261 Sycamore Dr", "Weybridge", "555-375-2897", "Suspended", "2025-04-07");
        MatchedBenefitRecord matchDiffPerson = matcher.evaluateMatch(r2, b1);
        if (matchDiffPerson.matchMetadata().confidenceScore() != 0.0) {
            throw new AssertionError("Expected score 0.0 for completely different person");
        }

        System.out.println("  ✓ IdentityMatcherTest passed all assertions.");
    }
}
