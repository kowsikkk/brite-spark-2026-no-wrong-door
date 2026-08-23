package nowrongdoor.model;

public enum MatchTier {
    EXACT("Exact match across demographic keys (Name, DOB, Address, Town)", 1.0),
    HIGH("High confidence match (Exact DOB and Name, matching Town)", 0.90),
    PROBABLE("Probable match (Exact DOB and Name, different address)", 0.75),
    POSSIBLE("Possible match (Exact DOB, partial name/address)", 0.50),
    UNCERTAIN("Uncertain match (below auto-merge confidence threshold)", 0.0);

    private final String description;
    private final double minConfidence;

    MatchTier(String description, double minConfidence) {
        this.description = description;
        this.minConfidence = minConfidence;
    }

    public String getDescription() {
        return description;
    }

    public double getMinConfidence() {
        return minConfidence;
    }
}
