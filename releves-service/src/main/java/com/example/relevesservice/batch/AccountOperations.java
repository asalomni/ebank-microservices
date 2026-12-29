package com.example.relevesservice.batch;

import com.example.relevesservice.ebank.OperationDto;

import java.util.List;

/** One item of the job: an account and its operations of the month, oldest first. */
public record AccountOperations(String accountId, String month, List<OperationDto> operations) {}
