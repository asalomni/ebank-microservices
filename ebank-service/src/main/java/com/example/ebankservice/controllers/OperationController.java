package com.example.ebankservice.controllers;

import com.example.ebankservice.entities.OperationType;
import com.example.ebankservice.model.OperationView;
import com.example.ebankservice.repository.BankAccountRepository;
import com.example.ebankservice.services.OperationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

@RestController
public class OperationController {
    record NewOperation(OperationType type, BigDecimal amount) {}

    private final OperationService operations;
    private final BankAccountRepository accounts;

    public OperationController(OperationService operations, BankAccountRepository accounts) {
        this.operations = operations;
        this.accounts = accounts;
    }

    @PostMapping("/accounts/{id}/operations")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public OperationView register(@PathVariable String id, @RequestBody NewOperation body, Authentication user) {
        checkAccess(id, user);
        return operations.register(id, body.type(), body.amount(), Instant.now());
    }

    @GetMapping("/accounts/{id}/operations")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADVISOR')")
    public List<OperationView> ofAccount(@PathVariable String id, @RequestParam YearMonth month, Authentication user) {
        checkAccess(id, user);
        return operations.ofAccount(id, month);
    }

    // Read by the monthly statement job, which has its own service account
    @GetMapping("/operations")
    @PreAuthorize("hasRole('BATCH')")
    public List<OperationView> ofMonth(@RequestParam YearMonth month) {
        return operations.ofMonth(month);
    }

    /** The user name of a token is the Keycloak user ID, the same value as ownerId. */
    private void checkAccess(String accountId, Authentication user) {
        var account = accounts.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        boolean advisor = user.getAuthorities().stream().anyMatch(a -> "ROLE_ADVISOR".equals(a.getAuthority()));
        if (!advisor && !user.getName().equals(account.getOwnerId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
