package io.quarkiverse.decionis.test;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.ApplicationScoped;

import io.quarkiverse.decionis.runtime.DecionisArgument;
import io.quarkiverse.decionis.runtime.DecionisGate;

/** A loan desk whose policy reads the loan and the amount, and never sees the note. */
@ApplicationScoped
public class Payouts {
    private final AtomicInteger runs = new AtomicInteger();

    @DecionisGate(action = "disburse_loan")
    public String disburse(@DecionisArgument("loan_id") String loan, @DecionisArgument("amount") BigDecimal amount,
            String note) {
        runs.incrementAndGet();
        return loan;
    }

    @RolesAllowed("teller")
    @DecionisGate(action = "disburse_loan")
    public String disburseAsTeller(@DecionisArgument("amount") BigDecimal amount) {
        runs.incrementAndGet();
        return "paid";
    }

    public int runs() {
        return runs.get();
    }

    public void reset() {
        runs.set(0);
    }
}
