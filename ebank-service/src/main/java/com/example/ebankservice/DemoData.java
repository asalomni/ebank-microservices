package com.example.ebankservice;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.repository.BankAccountRepository;
import com.example.ebankservice.services.OperationService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;

/** Fictitious accounts, with operations last month so that a statement can be generated. Runs once. */
@Component
@Profile("!test")
public class DemoData implements CommandLineRunner {
    // Same IDs as in keycloak/ebank-realm.json
    private static final String CLIENT1 = "11111111-1111-1111-1111-111111111111";
    private static final String CLIENT2 = "22222222-2222-2222-2222-222222222222";

    private final BankAccountRepository accounts;
    private final OperationService operations;

    public DemoData(BankAccountRepository accounts, OperationService operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @Override
    public void run(String... args) {
        if (accounts.count() > 0) return;
        account("ACC-001", "CURRENT-ACCOUNT", "5000.00", 1, CLIENT1);
        account("ACC-002", "SAVING-ACCOUNT", "20000.00", 1, CLIENT1);
        account("ACC-003", "CURRENT-ACCOUNT", "3200.00", 2, CLIENT2);
        account("ACC-004", "SAVING-ACCOUNT", "12500.00", 2, CLIENT2);
        // No owner and no operation: this account must not receive a statement
        account("ACC-005", "CURRENT-ACCOUNT", "900.00", 3, null);

        operation("ACC-001", 2, OperationType.CREDIT, "8000.00");
        operation("ACC-001", 5, OperationType.DEBIT, "2500.00");
        operation("ACC-001", 12, OperationType.DEBIT, "349.90");
        operation("ACC-001", 21, OperationType.DEBIT, "1200.50");
        operation("ACC-002", 3, OperationType.CREDIT, "1500.00");
        operation("ACC-003", 2, OperationType.CREDIT, "6500.00");
        operation("ACC-003", 9, OperationType.DEBIT, "780.00");
        operation("ACC-003", 25, OperationType.DEBIT, "410.25");
        operation("ACC-004", 15, OperationType.DEBIT, "1000.00");
    }

    private void account(String id, String type, String balance, long customerId, String ownerId) {
        accounts.save(BankAccount.builder().id(id).type(type).balance(new BigDecimal(balance))
                .customerId(customerId).ownerId(ownerId)
                .createdAt(lastMonth(1)).build());
    }

    private void operation(String accountId, int day, OperationType type, String amount) {
        operations.register(accountId, type, new BigDecimal(amount), lastMonth(day));
    }

    private static Instant lastMonth(int day) {
        return YearMonth.now(ZoneOffset.UTC).minusMonths(1).atDay(day).atTime(10, 0).toInstant(ZoneOffset.UTC);
    }
}
