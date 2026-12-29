package com.example.dataanalyticsservice;

import java.math.BigDecimal;

/** The fields of the "account-operations" event that this service needs (docs/contracts.md). */
public record OperationEvent(String accountId, String type, BigDecimal amount, String date) {}
