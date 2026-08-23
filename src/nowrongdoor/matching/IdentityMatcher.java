package nowrongdoor.matching;

import nowrongdoor.model.BenefitRecord;
import nowrongdoor.model.MatchMetadata;
import nowrongdoor.model.MatchTier;
import nowrongdoor.model.MatchedBenefitRecord;
import nowrongdoor.model.ResidentRecord;

import java.util.ArrayList;
import java.util.List;

public class IdentityMatcher {
    public static final double CONFIRMED_THRESHOLD = 0.70;
    public static final double POSSIBLE_THRESHOLD = 0.40;

    public MatchedBenefitRecord evaluateMatch(ResidentRecord resident, BenefitRecord benefit) {
        if (resident == null || benefit == null) {
            return null;
        }

        String resName = Normalizer.normalizeName(resident.firstName() + " " + resident.lastName());
        String benName = Normalizer.normalizeName(benefit.name());

        String resDob = Normalizer.normalizeDob(resident.dateOfBirth());
        String benDob = Normalizer.normalizeDob(benefit.born());

        String resAddr = Normalizer.normalizeAddress(resident.addressLine());
        String benAddr = Normalizer.normalizeAddress(benefit.addr());

        String resTown = Normalizer.normalizeTown(resident.city());
        String benTown = Normalizer.normalizeTown(benefit.town());

        List<String> reasons = new ArrayList<>();
        double score = 0.0;

        // 1. Check Date of Birth
        boolean dobMatch = !resDob.isEmpty() && resDob.equals(benDob);
        boolean dobMismatch = !resDob.isEmpty() && !benDob.isEmpty() && !resDob.equals(benDob);

        if (dobMismatch) {
            // Mismatched DOBs indicate different individuals
            return new MatchedBenefitRecord(benefit, new MatchMetadata(0.0, MatchTier.UNCERTAIN, List.of("Date of Birth mismatch (" + resDob + " vs " + benDob + ")")));
        }

        if (dobMatch) {
            score += 0.40;
            reasons.add("Exact Date of Birth match (" + resDob + ")");
        }

        // 2. Check Name
        if (!resName.isEmpty() && !benName.isEmpty()) {
            if (resName.equals(benName)) {
                score += 0.40;
                reasons.add("Exact Normalized Name match ('" + resName + "')");
            } else if (resName.contains(benName) || benName.contains(resName)) {
                score += 0.25;
                reasons.add("Partial Name containment match ('" + resName + "' ~ '" + benName + "')");
            } else {
                // Check if last names match
                String resLast = Normalizer.normalizeName(resident.lastName());
                String benLast = Normalizer.normalizeName(benefit.name().contains(",") ? benefit.name().split(",")[0] : "");
                if (!resLast.isEmpty() && resLast.equals(benLast)) {
                    score += 0.15;
                    reasons.add("Last name match ('" + resLast + "')");
                }
            }
        }

        // 3. Check Address
        if (!resAddr.isEmpty() && !benAddr.isEmpty()) {
            if (resAddr.equals(benAddr)) {
                score += 0.15;
                reasons.add("Exact Normalized Address match ('" + resAddr + "')");
            } else if (resAddr.contains(benAddr) || benAddr.contains(resAddr)) {
                score += 0.10;
                reasons.add("Partial Address match");
            }
        }

        // 4. Check Town
        if (!resTown.isEmpty() && !benTown.isEmpty() && resTown.equals(benTown)) {
            score += 0.05;
            reasons.add("Matching Municipality/Town ('" + resTown + "')");
        }

        // Round score to 2 decimal places
        score = Math.min(1.0, Math.round(score * 100.0) / 100.0);

        MatchTier tier;
        if (score >= 0.95) {
            tier = MatchTier.EXACT;
        } else if (score >= 0.85) {
            tier = MatchTier.HIGH;
        } else if (score >= 0.70) {
            tier = MatchTier.PROBABLE;
        } else if (score >= 0.40) {
            tier = MatchTier.POSSIBLE;
        } else {
            tier = MatchTier.UNCERTAIN;
        }

        return new MatchedBenefitRecord(benefit, new MatchMetadata(score, tier, reasons));
    }
}
