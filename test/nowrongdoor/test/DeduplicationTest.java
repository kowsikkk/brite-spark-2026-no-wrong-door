package nowrongdoor.test;

import nowrongdoor.model.ResidentRecord;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DeduplicationTest {
    public static void run() {
        System.out.println("[TEST] Running DeduplicationTest...");

        // Simulate page 1 and page 2 having overlapping records due to sort key instability
        List<ResidentRecord> page1 = List.of(
                new ResidentRecord("R-10001", "Ashley", "Kessler", "1983-01-23", "203 Hazel St", "Calder Central", "", "", ""),
                new ResidentRecord("R-10002", "Bob", "Smith", "1975-02-14", "100 Pine St", "Northgate", "", "", ""),
                new ResidentRecord("R-10003", "Carol", "Jones", "1980-03-21", "200 Oak Ave", "Weybridge", "", "", "")
        );

        // Page boundary slip serves R-10003 again on page 2
        List<ResidentRecord> page2 = List.of(
                new ResidentRecord("R-10003", "Carol", "Jones", "1980-03-21", "200 Oak Ave", "Weybridge", "", "", ""),
                new ResidentRecord("R-10004", "David", "Lee", "1992-07-11", "300 Elm Rd", "Ash Hill", "", "", "")
        );

        Set<String> seenIds = new HashSet<>();
        List<ResidentRecord> deduplicated = new ArrayList<>();
        int dupCount = 0;

        for (ResidentRecord r : page1) {
            if (seenIds.add(r.id())) {
                deduplicated.add(r);
            } else {
                dupCount++;
            }
        }

        for (ResidentRecord r : page2) {
            if (seenIds.add(r.id())) {
                deduplicated.add(r);
            } else {
                dupCount++;
            }
        }

        if (deduplicated.size() != 4) {
            throw new AssertionError("Expected 4 unique records, got " + deduplicated.size());
        }
        if (dupCount != 1) {
            throw new AssertionError("Expected 1 duplicate identified and skipped, got " + dupCount);
        }

        System.out.println("  ✓ DeduplicationTest passed all assertions.");
    }
}
