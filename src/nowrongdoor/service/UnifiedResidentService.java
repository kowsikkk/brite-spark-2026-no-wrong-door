package nowrongdoor.service;

import nowrongdoor.adapter.BenefitsRegisterAdapter;
import nowrongdoor.adapter.FetchResult;
import nowrongdoor.adapter.ResidentIndexAdapter;
import nowrongdoor.matching.IdentityMatcher;
import nowrongdoor.matching.Normalizer;
import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.MatchedBenefitRecord;
import nowrongdoor.model.ResidentRecord;
import nowrongdoor.model.SourceHealth;
import nowrongdoor.model.SourceStatus;
import nowrongdoor.model.SystemStatus;
import nowrongdoor.model.UnifiedResidentView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class UnifiedResidentService {
    private final ResidentIndexAdapter residentAdapter;
    private final BenefitsRegisterAdapter benefitsAdapter;
    private final IdentityMatcher identityMatcher;
    private final ExecutorService executorService;

    public UnifiedResidentService(ResidentIndexAdapter residentAdapter, BenefitsRegisterAdapter benefitsAdapter, IdentityMatcher identityMatcher) {
        this.residentAdapter = residentAdapter;
        this.benefitsAdapter = benefitsAdapter;
        this.identityMatcher = identityMatcher != null ? identityMatcher : new IdentityMatcher();
        this.executorService = Executors.newFixedThreadPool(8);
    }

    public UnifiedResidentView getUnifiedResident(String residentId) {
        // Fetch in parallel for maximum performance
        CompletableFuture<FetchResult<ResidentRecord>> residentFuture =
                CompletableFuture.supplyAsync(() -> residentAdapter.getResidentById(residentId), executorService);

        CompletableFuture<FetchResult<List<BenefitRecord>>> benefitsFuture =
                CompletableFuture.supplyAsync(() -> benefitsAdapter.getAllBenefits(false), executorService);

        FetchResult<ResidentRecord> residentResult;
        FetchResult<List<BenefitRecord>> benefitsResult;

        try {
            residentResult = residentFuture.get();
        } catch (Exception e) {
            residentResult = FetchResult.degraded(null, "resident_index", 0, "Execution failure: " + e.getMessage(), 1, "N/A");
        }

        try {
            benefitsResult = benefitsFuture.get();
        } catch (Exception e) {
            benefitsResult = FetchResult.degraded(null, "benefits_register", 0, "Execution failure: " + e.getMessage(), 1, benefitsAdapter.getCircuitBreaker().getState().name());
        }

        ResidentRecord resident = residentResult.data();
        List<MatchedBenefitRecord> confirmedMatches = new ArrayList<>();
        List<MatchedBenefitRecord> unconfirmedMatches = new ArrayList<>();

        if (resident != null && benefitsResult.data() != null) {
            for (BenefitRecord benefit : benefitsResult.data()) {
                MatchedBenefitRecord match = identityMatcher.evaluateMatch(resident, benefit);
                if (match != null && match.matchMetadata() != null) {
                    double score = match.matchMetadata().confidenceScore();
                    if (score >= IdentityMatcher.CONFIRMED_THRESHOLD) {
                        confirmedMatches.add(match);
                    } else if (score >= IdentityMatcher.POSSIBLE_THRESHOLD) {
                        unconfirmedMatches.add(match);
                    }
                }
            }
        }

        // Build degradation policy metadata
        Map<String, SourceHealth> sources = new HashMap<>();
        sources.put("resident_index", residentResult.health());
        sources.put("benefits_register", benefitsResult.health());

        boolean isDegraded = residentResult.health().status() != SourceStatus.UP ||
                             benefitsResult.health().status() != SourceStatus.UP;

        boolean isComplete = residentResult.health().status() == SourceStatus.UP &&
                             benefitsResult.health().status() == SourceStatus.UP;

        String degradationSummary = null;
        if (residentResult.health().status() == SourceStatus.NOT_FOUND) {
            degradationSummary = "Resident not found in Resident Index";
        } else if (benefitsResult.health().status() != SourceStatus.UP) {
            degradationSummary = "Benefits Register service unavailable (" +
                    (benefitsResult.health().error() != null ? benefitsResult.health().error() : benefitsResult.health().status().name()) +
                    "); resident profile returned without benefit records.";
        } else if (residentResult.health().status() != SourceStatus.UP) {
            degradationSummary = "Resident Index service unavailable (" +
                    (residentResult.health().error() != null ? residentResult.health().error() : residentResult.health().status().name()) +
                    ").";
        }

        SystemStatus systemStatus = new SystemStatus(isComplete, isDegraded, degradationSummary, sources);
        return new UnifiedResidentView(resident, confirmedMatches, unconfirmedMatches, systemStatus);
    }

    public List<UnifiedResidentView> searchResidents(String query, int page, int pageSize) {
        FetchResult<List<ResidentRecord>> residentListResult = residentAdapter.getAllResidents(false);
        List<ResidentRecord> allResidents = residentListResult.data() != null ? residentListResult.data() : List.of();

        // Filter
        List<ResidentRecord> filtered = new ArrayList<>();
        String normalizedQuery = query != null ? query.trim().toLowerCase() : "";

        for (ResidentRecord r : allResidents) {
            if (normalizedQuery.isEmpty()) {
                filtered.add(r);
            } else {
                String fullName = (r.firstName() + " " + r.lastName()).toLowerCase();
                String address = (r.addressLine() + " " + r.city()).toLowerCase();
                if (r.id().toLowerCase().contains(normalizedQuery) ||
                    fullName.contains(normalizedQuery) ||
                    r.dateOfBirth().contains(normalizedQuery) ||
                    address.contains(normalizedQuery)) {
                    filtered.add(r);
                }
            }
        }

        // Paging
        int fromIndex = Math.max(0, (page - 1) * pageSize);
        int toIndex = Math.min(filtered.size(), fromIndex + pageSize);
        List<ResidentRecord> pagedResidents = (fromIndex < filtered.size()) ? filtered.subList(fromIndex, toIndex) : List.of();

        // Fetch benefits
        FetchResult<List<BenefitRecord>> benefitsResult = benefitsAdapter.getAllBenefits(false);
        List<BenefitRecord> allBenefits = benefitsResult.data() != null ? benefitsResult.data() : List.of();

        Map<String, SourceHealth> sources = new HashMap<>();
        sources.put("resident_index", residentListResult.health());
        sources.put("benefits_register", benefitsResult.health());

        boolean isDegraded = residentListResult.health().status() != SourceStatus.UP ||
                             benefitsResult.health().status() != SourceStatus.UP;
        boolean isComplete = !isDegraded;

        String degradationSummary = null;
        if (benefitsResult.health().status() != SourceStatus.UP) {
            degradationSummary = "Benefits Register service unavailable (" +
                    (benefitsResult.health().error() != null ? benefitsResult.health().error() : benefitsResult.health().status().name()) +
                    "); resident list returned without benefit records.";
        }

        SystemStatus systemStatus = new SystemStatus(isComplete, isDegraded, degradationSummary, sources);

        List<UnifiedResidentView> result = new ArrayList<>();
        for (ResidentRecord res : pagedResidents) {
            List<MatchedBenefitRecord> confirmedMatches = new ArrayList<>();
            List<MatchedBenefitRecord> unconfirmedMatches = new ArrayList<>();

            for (BenefitRecord ben : allBenefits) {
                MatchedBenefitRecord match = identityMatcher.evaluateMatch(res, ben);
                if (match != null && match.matchMetadata() != null) {
                    double score = match.matchMetadata().confidenceScore();
                    if (score >= IdentityMatcher.CONFIRMED_THRESHOLD) {
                        confirmedMatches.add(match);
                    } else if (score >= IdentityMatcher.POSSIBLE_THRESHOLD) {
                        unconfirmedMatches.add(match);
                    }
                }
            }

            result.add(new UnifiedResidentView(res, confirmedMatches, unconfirmedMatches, systemStatus));
        }

        return result;
    }

    public int getTotalResidentCount(String query) {
        FetchResult<List<ResidentRecord>> residentListResult = residentAdapter.getAllResidents(false);
        List<ResidentRecord> allResidents = residentListResult.data() != null ? residentListResult.data() : List.of();
        if (query == null || query.trim().isEmpty()) {
            return allResidents.size();
        }
        String normalizedQuery = query.trim().toLowerCase();
        int count = 0;
        for (ResidentRecord r : allResidents) {
            String fullName = (r.firstName() + " " + r.lastName()).toLowerCase();
            String address = (r.addressLine() + " " + r.city()).toLowerCase();
            if (r.id().toLowerCase().contains(normalizedQuery) ||
                fullName.contains(normalizedQuery) ||
                r.dateOfBirth().contains(normalizedQuery) ||
                address.contains(normalizedQuery)) {
                count++;
            }
        }
        return count;
    }

    public Map<String, SourceHealth> getSystemHealth() {
        Map<String, SourceHealth> healthMap = new HashMap<>();
        healthMap.put("resident_index", residentAdapter.checkHealth());
        healthMap.put("benefits_register", benefitsAdapter.checkHealth());
        return healthMap;
    }

    public ResidentIndexAdapter getResidentAdapter() {
        return residentAdapter;
    }

    public BenefitsRegisterAdapter getBenefitsAdapter() {
        return benefitsAdapter;
    }

    public void shutdown() {
        executorService.shutdown();
    }
}
