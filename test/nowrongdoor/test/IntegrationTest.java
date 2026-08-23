package nowrongdoor.test;

import nowrongdoor.adapter.BenefitsRegisterAdapter;
import nowrongdoor.adapter.ResidentIndexAdapter;
import nowrongdoor.matching.IdentityMatcher;
import nowrongdoor.model.MatchedBenefitRecord;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.model.UnifiedResidentView;
import nowrongdoor.service.UnifiedResidentService;

import java.util.List;

public class IntegrationTest {
    public static void run() {
        System.out.println("[TEST] Running IntegrationTest against mock services...");

        ResidentIndexAdapter residentAdapter = new ResidentIndexAdapter("http://127.0.0.1:8081");
        BenefitsRegisterAdapter benefitsAdapter = new BenefitsRegisterAdapter("http://127.0.0.1:8082");
        IdentityMatcher matcher = new IdentityMatcher();

        UnifiedResidentService service = new UnifiedResidentService(residentAdapter, benefitsAdapter, matcher);

        // Test 1: Fetch Ashley Kessler (R-10001)
        UnifiedResidentView view = service.getUnifiedResident("R-10001");
        if (view.resident() == null) {
            throw new AssertionError("Resident R-10001 should be found in REST service");
        }
        if (!"Ashley".equals(view.resident().firstName()) || !"Kessler".equals(view.resident().lastName())) {
            throw new AssertionError("Resident name mismatch: " + view.resident().firstName() + " " + view.resident().lastName());
        }

        System.out.println("  Fetched resident: " + view.resident().id() + " -> " + view.resident().firstName() + " " + view.resident().lastName());

        // If benefits service is up, check matched benefit
        if (view.systemStatus().sources().get("benefits_register").status() == SourceStatus.UP) {
            List<MatchedBenefitRecord> benefits = view.benefits();
            if (!benefits.isEmpty()) {
                MatchedBenefitRecord match = benefits.get(0);
                System.out.println("  Matched benefit ref: " + match.benefit().ref() +
                        ", score: " + match.matchMetadata().confidenceScore() +
                        ", tier: " + match.matchMetadata().confidenceTier());
                if (!"CA/2016/4001".equals(match.benefit().ref())) {
                    throw new AssertionError("Expected benefit CA/2016/4001, got: " + match.benefit().ref());
                }
            }
        } else {
            System.out.println("  (Note: Benefits service degraded/500 on this call as expected for intermittent failure)");
        }

        // Test 2: Search residents with query
        List<UnifiedResidentView> searchResults = service.searchResidents("Kessler", 1, 10);
        if (searchResults.isEmpty()) {
            throw new AssertionError("Search for 'Kessler' should return at least 1 resident");
        }
        System.out.println("  Search for 'Kessler' returned " + searchResults.size() + " records");

        // Test 3: Deduplication in getAllResidents
        var allResidentsResult = residentAdapter.getAllResidents(true);
        if (allResidentsResult.data() == null || allResidentsResult.data().isEmpty()) {
            throw new AssertionError("getAllResidents returned empty");
        }
        System.out.println("  Total deduplicated residents in index: " + allResidentsResult.data().size());

        service.shutdown();
        System.out.println("  ✓ IntegrationTest passed all assertions.");
    }
}
