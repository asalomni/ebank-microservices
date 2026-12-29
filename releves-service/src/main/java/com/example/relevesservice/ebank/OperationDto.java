package com.example.relevesservice.ebank;

import java.math.BigDecimal;

/** Operation returned by ebank-service (docs/contracts.md). */
public record OperationDto(Long operationId, String accountId, String ownerId, String type,
                           BigDecimal amount, BigDecimal balanceAfter, String date) {}
