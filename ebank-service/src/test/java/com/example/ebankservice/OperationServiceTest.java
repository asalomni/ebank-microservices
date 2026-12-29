package com.example.ebankservice;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.model.OperationEvent;
import com.example.ebankservice.repository.BankAccountRepository;
import com.example.ebankservice.repository.OperationRepository;
import com.example.ebankservice.services.OperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OperationServiceTest {
    private final BankAccountRepository accounts = mock(BankAccountRepository.class);
    private final OperationRepository operations = mock(OperationRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final OperationService service = new OperationService(accounts, operations, events);
    private final BankAccount account = BankAccount.builder().id("ACC-1").balance(new BigDecimal("100.00")).build();

    @BeforeEach
    void setUp() {
        when(accounts.findForUpdate("ACC-1")).thenReturn(Optional.of(account));
        when(operations.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void aDebitLowersTheBalanceAndPublishesAnEvent() {
        var result = service.register("ACC-1", OperationType.DEBIT, new BigDecimal("30.50"), Instant.now());
        assertEquals(new BigDecimal("69.50"), account.getBalance());
        assertEquals(new BigDecimal("69.50"), result.balanceAfter());
        verify(events).publishEvent(any(OperationEvent.class));
    }

    @Test
    void aDebitLargerThanTheBalanceIsRefused() {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.register("ACC-1", OperationType.DEBIT, new BigDecimal("100.01"), Instant.now()));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(new BigDecimal("100.00"), account.getBalance());
        verifyNoInteractions(events);
    }

    @Test
    void negativeAmountsAreRefused() {
        assertThrows(ResponseStatusException.class,
                () -> service.register("ACC-1", OperationType.CREDIT, new BigDecimal("-1"), Instant.now()));
    }
}
