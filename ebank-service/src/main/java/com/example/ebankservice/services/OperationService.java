package com.example.ebankservice.services;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.Operation;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.model.OperationEvent;
import com.example.ebankservice.model.OperationView;
import com.example.ebankservice.repository.BankAccountRepository;
import com.example.ebankservice.repository.OperationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class OperationService {

    private final BankAccountRepository accounts;
    private final OperationRepository operations;
    private final ApplicationEventPublisher events;

    public OperationService(BankAccountRepository accounts, OperationRepository operations,
                            ApplicationEventPublisher events) {
        this.accounts = accounts;
        this.operations = operations;
        this.events = events;
    }

    /** Changes the balance and saves the operation in one transaction. OperationPublisher then informs Kafka. */
    @Transactional
    public OperationView register(String accountId, OperationType type, BigDecimal amount, Instant date) {
        if (type == null || amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid type or amount");
        BankAccount account = accounts.findForUpdate(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));

        BigDecimal balance = type == OperationType.CREDIT
                ? account.getBalance().add(amount)
                : account.getBalance().subtract(amount);
        if (balance.signum() < 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient balance");

        account.setBalance(balance);
        accounts.save(account);
        Operation operation = operations.save(Operation.builder()
                .accountId(accountId).ownerId(account.getOwnerId())
                .type(type).amount(amount).balanceAfter(balance).date(date)
                .build());
        events.publishEvent(OperationEvent.of(operation));
        return OperationView.of(operation);
    }

    public List<OperationView> ofAccount(String accountId, YearMonth month) {
        return operations.findInPeriod(accountId, start(month), start(month.plusMonths(1)))
                .stream().map(OperationView::of).toList();
    }

    public List<OperationView> ofMonth(YearMonth month) {
        return operations.findInPeriod(start(month), start(month.plusMonths(1)))
                .stream().map(OperationView::of).toList();
    }

    private static Instant start(YearMonth month) {
        return month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
