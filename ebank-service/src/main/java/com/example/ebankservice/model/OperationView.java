package com.example.ebankservice.model;

import com.example.ebankservice.entities.Operation;

import java.math.BigDecimal;

/** Format shared with releves-service (docs/contracts.md). */
public record OperationView(Long operationId, String accountId, String ownerId, String type,
                            BigDecimal amount, BigDecimal balanceAfter, String date) {
    public static OperationView of(Operation o) {
        return new OperationView(o.getId(), o.getAccountId(), o.getOwnerId(), o.getType().name(),
                o.getAmount(), o.getBalanceAfter(), o.getDate().toString());
    }
}
