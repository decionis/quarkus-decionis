package io.quarkiverse.decionis.test;

import java.util.concurrent.atomic.AtomicInteger;

import jakarta.enterprise.context.ApplicationScoped;

import com.decionis.DecisionResponse;

import io.quarkiverse.decionis.runtime.DecionisBlockMode;
import io.quarkiverse.decionis.runtime.DecionisDecisionContext;
import io.quarkiverse.decionis.runtime.DecionisGate;

/** A loan desk an agent works: disbursements run only within the authority the policy gives it. */
@ApplicationScoped
public class Disbursements {
    private final AtomicInteger runs = new AtomicInteger();

    @DecionisGate(action = "disburse_loan")
    public String disburse(String loan) {
        runs.incrementAndGet();
        return loan + ":" + DecionisDecisionContext.current().map(DecisionResponse::getStatus).orElse(null);
    }

    @DecionisGate(action = "disburse_over_limit")
    public String disburseOverLimit(String loan) {
        runs.incrementAndGet();
        return loan;
    }

    @DecionisGate(action = "disburse_over_limit", onBlock = DecionisBlockMode.RETURN_NULL)
    public String disburseOverLimitQuietly(String loan) {
        runs.incrementAndGet();
        return loan;
    }

    public int runs() {
        return runs.get();
    }

    public void reset() {
        runs.set(0);
    }
}
