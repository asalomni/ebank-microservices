package com.example.ebankservice.model;

import com.example.ebankservice.entities.Operation;

import java.math.BigDecimal;
import java.util.UUID;

/** Kafka message of the topic "account-operations" (docs/contracts.md). */
public record OperationEvent(String eventId, Long operationId, String accountId, String ownerId, String type,
                             BigDecimal amount, BigDecimal balanceAfter, String date) {
    public static OperationEvent of(Operation o) {
        return new OperationEvent(UUID.randomUUID().toString(), o.getId(), o.getAccountId(), o.getOwnerId(),
                o.getType().name(), o.getAmount(), o.getBalanceAfter(), o.getDate().toString());
    }
}
