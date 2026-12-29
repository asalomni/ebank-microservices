package com.example.relevesservice;

import com.example.relevesservice.batch.AccountOperations;
import com.example.relevesservice.batch.StatementProcessor;
import com.example.relevesservice.ebank.OperationDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatementProcessorTest {
    private final StatementProcessor processor = new StatementProcessor();

    @Test
    void calculatesTheBalancesAndTotals() {
        var statement = processor.process(new AccountOperations("ACC-1", "2026-11", List.of(
                operation(1, "CREDIT", "8000.00", "13000.00"),
                operation(2, "DEBIT", "2500.00", "10500.00"),
                operation(3, "DEBIT", "349.90", "10150.10"))));
        assertEquals(new BigDecimal("5000.00"), statement.getOpeningBalance());
        assertEquals(new BigDecimal("10150.10"), statement.getClosingBalance());
        assertEquals(new BigDecimal("2849.90"), statement.getTotalDebits());
        assertEquals(new BigDecimal("8000.00"), statement.getTotalCredits());
        assertEquals(3, statement.getLines().size());
    }

    @Test
    void refusesOperationsThatDoNotMatchTheBalance() {
        var item = new AccountOperations("ACC-1", "2026-11", List.of(
                operation(1, "CREDIT", "100.00", "100.00"),
                operation(2, "DEBIT", "30.00", "99.00")));
        assertThrows(IllegalStateException.class, () -> processor.process(item));
    }

    private static OperationDto operation(long id, String type, String amount, String balanceAfter) {
        return new OperationDto(id, "ACC-1", "client-a", type, new BigDecimal(amount), new BigDecimal(balanceAfter),
                "2026-11-0" + id + "T10:00:00Z");
    }
}
