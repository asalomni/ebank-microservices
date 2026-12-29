package com.example.relevesservice.batch;

import com.example.relevesservice.ebank.OperationDto;
import com.example.relevesservice.statement.Statement;
import com.example.relevesservice.statement.StatementLine;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

/** Calculates the balances and totals of one account. */
@Component
public class StatementProcessor implements ItemProcessor<AccountOperations, Statement> {

    @Override
    public Statement process(AccountOperations item) {
        BigDecimal debits = BigDecimal.ZERO;
        BigDecimal credits = BigDecimal.ZERO;
        var statement = new Statement();
        for (OperationDto o : item.operations()) {
            if (isDebit(o)) debits = debits.add(o.amount());
            else credits = credits.add(o.amount());
            statement.getLines().add(new StatementLine(o.operationId(), o.date(), o.type(), o.amount(), o.balanceAfter()));
        }
        OperationDto first = item.operations().getFirst();
        OperationDto last = item.operations().getLast();
        // Balance before the first operation = balance after it, with the operation cancelled
        BigDecimal opening = isDebit(first)
                ? first.balanceAfter().add(first.amount())
                : first.balanceAfter().subtract(first.amount());
        if (opening.add(credits).subtract(debits).compareTo(last.balanceAfter()) != 0)
            throw new IllegalStateException("The operations of " + item.accountId() + " do not match its balance");

        statement.setAccountId(item.accountId());
        statement.setOwnerId(first.ownerId());
        statement.setMonth(item.month());
        statement.setOpeningBalance(opening);
        statement.setClosingBalance(last.balanceAfter());
        statement.setTotalDebits(debits);
        statement.setTotalCredits(credits);
        statement.setGeneratedAt(Instant.now());
        return statement;
    }

    private static boolean isDebit(OperationDto o) { return "DEBIT".equals(o.type()); }
}
