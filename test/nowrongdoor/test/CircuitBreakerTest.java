package nowrongdoor.test;

import nowrongdoor.resilience.CircuitBreaker;

public class CircuitBreakerTest {
    public static void run() {
        System.out.println("[TEST] Running CircuitBreakerTest...");

        // Threshold = 2 failures, reset timeout = 100ms
        CircuitBreaker cb = new CircuitBreaker("test_cb", 2, 100, 1);

        if (cb.getState() != CircuitBreaker.State.CLOSED) {
            throw new AssertionError("Initial state should be CLOSED");
        }
        if (!cb.allowExecution()) {
            throw new AssertionError("Should allow execution when CLOSED");
        }

        // 1st failure
        cb.recordFailure();
        if (cb.getState() != CircuitBreaker.State.CLOSED) {
            throw new AssertionError("Should still be CLOSED after 1 failure");
        }

        // 2nd failure -> transitions to OPEN
        cb.recordFailure();
        if (cb.getState() != CircuitBreaker.State.OPEN) {
            throw new AssertionError("Should be OPEN after 2 failures");
        }
        if (cb.allowExecution()) {
            throw new AssertionError("Should NOT allow execution when OPEN");
        }

        // Wait for reset timeout
        try {
            Thread.sleep(150);
        } catch (InterruptedException ignored) {}

        // Next call should allow execution and transition to HALF_OPEN
        if (!cb.allowExecution()) {
            throw new AssertionError("Should allow trial execution after reset timeout");
        }
        if (cb.getState() != CircuitBreaker.State.HALF_OPEN) {
            throw new AssertionError("Should be HALF_OPEN during probe");
        }

        // Successful execution closes circuit
        cb.recordSuccess();
        if (cb.getState() != CircuitBreaker.State.CLOSED) {
            throw new AssertionError("Should be CLOSED after successful probe");
        }

        System.out.println("  ✓ CircuitBreakerTest passed all assertions.");
    }
}
