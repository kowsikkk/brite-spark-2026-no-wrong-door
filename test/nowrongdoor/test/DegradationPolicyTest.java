package nowrongdoor.test;

import nowrongdoor.adapter.BenefitsRegisterAdapter;
import nowrongdoor.adapter.ResidentIndexAdapter;
import nowrongdoor.matching.IdentityMatcher;
import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.ResidentRecord;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.model.UnifiedResidentView;
import nowrongdoor.resilience.CircuitBreaker;
import nowrongdoor.resilience.RetryPolicy;
import nowrongdoor.service.UnifiedResidentService;

import java.time.Duration;

public class DegradationPolicyTest {
    public static void run() {
        System.out.println("[TEST] Running DegradationPolicyTest...");

        // 1. Test with Mocked/Simulated Degraded Service (pointing to non-existent port 9999 for benefits)
        ResidentIndexAdapter residentAdapter = new ResidentIndexAdapter("http://127.0.0.1:8081");
        CircuitBreaker cb = new CircuitBreaker("benefits_test", 1, 5000, 1);
        BenefitsRegisterAdapter degradedBenefitsAdapter = new BenefitsRegisterAdapter(
                "http://127.0.0.1:9999", // Broken upstream
                Duration.ofMillis(300),
                1000,
                RetryPolicy.noRetry(),
                cb
        );

        UnifiedResidentService service = new UnifiedResidentService(
                residentAdapter,
                degradedBenefitsAdapter,
                new IdentityMatcher()
        );

        // Fetch resident R-10001 (which exists in REST index)
        UnifiedResidentView view = service.getUnifiedResident("R-10001");

        // Verify Floor: Graceful degradation
        if (view.resident() == null) {
            throw new AssertionError("Resident data must NOT be lost when benefits service is down");
        }
        if (!"R-10001".equals(view.resident().id())) {
            throw new AssertionError("Resident ID mismatch");
        }
        if (!view.systemStatus().degraded()) {
            throw new AssertionError("System status must report degraded: true");
        }
        if (view.systemStatus().unifiedViewComplete()) {
            throw new AssertionError("Unified view complete must be false when benefits source failed");
        }
        if (view.systemStatus().degradationSummary() == null || view.systemStatus().degradationSummary().isEmpty()) {
            throw new AssertionError("Degradation summary must explain what is missing");
        }

        SourceStatus benefitsStatus = view.systemStatus().sources().get("benefits_register").status();
        if (benefitsStatus != SourceStatus.DEGRADED && benefitsStatus != SourceStatus.DOWN && benefitsStatus != SourceStatus.CIRCUIT_OPEN) {
            throw new AssertionError("Benefits source must be marked DEGRADED/DOWN, got: " + benefitsStatus);
        }

        service.shutdown();
        System.out.println("  ✓ DegradationPolicyTest passed all assertions.");
    }
}
