package com.example.dataanalyticsservice;

import java.math.BigDecimal;

/** Number of operations and total amounts. */
public record Totals(long count, BigDecimal debits, BigDecimal credits) {
    public static final Totals ZERO = new Totals(0, BigDecimal.ZERO, BigDecimal.ZERO);

    public Totals add(String type, BigDecimal amount) {
        return "DEBIT".equals(type)
                ? new Totals(count + 1, debits.add(amount), credits)
                : new Totals(count + 1, debits, credits.add(amount));
    }

    public Totals add(Totals other) {
        return new Totals(count + other.count, debits.add(other.debits), credits.add(other.credits));
    }
}
