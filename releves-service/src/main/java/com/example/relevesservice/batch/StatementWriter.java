package com.example.relevesservice.batch;

import com.example.relevesservice.statement.Statement;
import com.example.relevesservice.statement.StatementRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

/** Replaces the statement of the same account and month if it exists, so a second run creates no duplicate. */
@Component
public class StatementWriter implements ItemWriter<Statement> {
    private final StatementRepository repository;

    public StatementWriter(StatementRepository repository) {
        this.repository = repository;
    }

    @Override
    public void write(Chunk<? extends Statement> chunk) {
        for (Statement statement : chunk) {
            repository.findByAccountIdAndMonth(statement.getAccountId(), statement.getMonth())
                    .ifPresent(existing -> statement.setId(existing.getId()));
            repository.save(statement);
        }
    }
}
