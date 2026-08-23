package nowrongdoor;

import nowrongdoor.adapter.BenefitsRegisterAdapter;
import nowrongdoor.adapter.ResidentIndexAdapter;
import nowrongdoor.config.AppConfig;
import nowrongdoor.matching.IdentityMatcher;
import nowrongdoor.resilience.CircuitBreaker;
import nowrongdoor.resilience.RetryPolicy;
import nowrongdoor.server.UnifiedHttpServer;
import nowrongdoor.service.UnifiedResidentService;

public class Main {
    public static void main(String[] args) {
        try {
            AppConfig config = AppConfig.fromArgsAndEnv(args);

            ResidentIndexAdapter residentAdapter = new ResidentIndexAdapter(
                    config.getRestServiceUrl(),
                    config.getRequestTimeout(),
                    config.getCacheTtlMillis()
            );

            CircuitBreaker circuitBreaker = new CircuitBreaker(
                    "benefits_register",
                    config.getCircuitBreakerThreshold(),
                    config.getCircuitBreakerResetTimeoutMillis(),
                    1
            );

            RetryPolicy retryPolicy = new RetryPolicy(
                    config.getMaxRetryAttempts(),
                    200,
                    2.0,
                    1000
            );

            BenefitsRegisterAdapter benefitsAdapter = new BenefitsRegisterAdapter(
                    config.getXmlServiceUrl(),
                    config.getRequestTimeout(),
                    config.getCacheTtlMillis(),
                    retryPolicy,
                    circuitBreaker
            );

            IdentityMatcher identityMatcher = new IdentityMatcher();

            UnifiedResidentService service = new UnifiedResidentService(
                    residentAdapter,
                    benefitsAdapter,
                    identityMatcher
            );

            UnifiedHttpServer server = new UnifiedHttpServer(config, service);
            server.start();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down Unified Resident Gateway...");
                server.stop();
            }));

        } catch (Exception e) {
            System.err.println("Fatal startup error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
