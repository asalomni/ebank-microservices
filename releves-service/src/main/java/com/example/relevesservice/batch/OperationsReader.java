package com.example.relevesservice.batch;

import com.example.relevesservice.ebank.BatchToken;
import com.example.relevesservice.ebank.EbankClient;
import com.example.relevesservice.ebank.OperationDto;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.List;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Reads the operations of the month and returns them one account at a time.
 * Accounts without any operation never appear, so they get no statement.
 */
@Component
@StepScope
public class OperationsReader implements ItemReader<AccountOperations> {
    private final EbankClient ebank;
    private final BatchToken token;
    private final String month;
    private Iterator<AccountOperations> accounts;

    public OperationsReader(EbankClient ebank, BatchToken token, @Value("#{jobParameters['month']}") String month) {
        this.ebank = ebank;
        this.token = token;
        this.month = month;
    }

    @Override
    public AccountOperations read() {
        if (accounts == null) {
            accounts = ebank.operations(month, token.authorization()).stream()
                    .collect(Collectors.groupingBy(OperationDto::accountId, TreeMap::new, Collectors.<OperationDto>toList()))
                    .entrySet().stream()
                    .map(e -> new AccountOperations(e.getKey(), month, List.copyOf(e.getValue())))
                    .iterator();
        }
        return accounts.hasNext() ? accounts.next() : null;
    }
}
