package nowrongdoor.resilience;

import java.util.Random;

public class RetryPolicy {
    private final int maxAttempts;
    private final long initialBackoffMillis;
    private final double backoffMultiplier;
    private final long maxBackoffMillis;
    private final Random random = new Random();

    public RetryPolicy(int maxAttempts, long initialBackoffMillis, double backoffMultiplier, long maxBackoffMillis) {
        this.maxAttempts = Math.max(1, maxAttempts);
        this.initialBackoffMillis = initialBackoffMillis;
        this.backoffMultiplier = backoffMultiplier;
        this.maxBackoffMillis = maxBackoffMillis;
    }

    public static RetryPolicy defaultPolicy() {
        return new RetryPolicy(3, 200, 2.0, 1000);
    }

    public static RetryPolicy noRetry() {
        return new RetryPolicy(1, 0, 1.0, 0);
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void pauseBeforeAttempt(int attempt) {
        if (attempt <= 1) return;
        long backoff = (long) (initialBackoffMillis * Math.pow(backoffMultiplier, attempt - 2));
        backoff = Math.min(backoff, maxBackoffMillis);
        long jitter = random.nextInt(50);
        try {
            Thread.sleep(backoff + jitter);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
