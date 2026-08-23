package nowrongdoor.resilience;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class CircuitBreaker {
    public enum State {
        CLOSED,
        OPEN,
        HALF_OPEN
    }

    private final String name;
    private final int failureThreshold;
    private final long resetTimeoutMillis;
    private final int halfOpenSuccessThreshold;

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicInteger halfOpenSuccesses = new AtomicInteger(0);
    private final AtomicLong lastStateChangeTimestamp = new AtomicLong(System.currentTimeMillis());

    public CircuitBreaker(String name, int failureThreshold, long resetTimeoutMillis, int halfOpenSuccessThreshold) {
        this.name = name;
        this.failureThreshold = failureThreshold;
        this.resetTimeoutMillis = resetTimeoutMillis;
        this.halfOpenSuccessThreshold = halfOpenSuccessThreshold;
    }

    public CircuitBreaker(String name) {
        this(name, 3, 15000, 1);
    }

    public boolean allowExecution() {
        State currentState = state.get();
        if (currentState == State.CLOSED) {
            return true;
        }

        if (currentState == State.OPEN) {
            long now = System.currentTimeMillis();
            if (now - lastStateChangeTimestamp.get() >= resetTimeoutMillis) {
                if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                    lastStateChangeTimestamp.set(now);
                    halfOpenSuccesses.set(0);
                    return true;
                }
            }
            return false;
        }

        // HALF_OPEN
        return true;
    }

    public void recordSuccess() {
        State currentState = state.get();
        if (currentState == State.HALF_OPEN) {
            int successes = halfOpenSuccesses.incrementAndGet();
            if (successes >= halfOpenSuccessThreshold) {
                transitionTo(State.CLOSED);
                consecutiveFailures.set(0);
            }
        } else if (currentState == State.CLOSED) {
            consecutiveFailures.set(0);
        }
    }

    public void recordFailure() {
        State currentState = state.get();
        if (currentState == State.HALF_OPEN) {
            transitionTo(State.OPEN);
        } else if (currentState == State.CLOSED) {
            int failures = consecutiveFailures.incrementAndGet();
            if (failures >= failureThreshold) {
                transitionTo(State.OPEN);
            }
        }
    }

    private void transitionTo(State newState) {
        state.set(newState);
        lastStateChangeTimestamp.set(System.currentTimeMillis());
    }

    public State getState() {
        // Evaluate if OPEN should transition to HALF_OPEN
        if (state.get() == State.OPEN) {
            long now = System.currentTimeMillis();
            if (now - lastStateChangeTimestamp.get() >= resetTimeoutMillis) {
                if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                    lastStateChangeTimestamp.set(now);
                    halfOpenSuccesses.set(0);
                }
            }
        }
        return state.get();
    }

    public void reset() {
        transitionTo(State.CLOSED);
        consecutiveFailures.set(0);
        halfOpenSuccesses.set(0);
    }

    public String getName() {
        return name;
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures.get();
    }
}
