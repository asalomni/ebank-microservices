package com.example.ebankservice.controllers;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.services.EbankService;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class EbankRestController {

    private final EbankService ebankService;

    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<BankAccount> getAllBankAccounts() {
        return ebankService.getAllBankAccounts();
    }

    @GetMapping("/accounts/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<BankAccount> mine(@AuthenticationPrincipal Jwt jwt) {
        return ebankService.getAccountsOf(jwt.getSubject());
    }

    @GetMapping("/accounts/{id}")
    @PostAuthorize("hasRole('ADVISOR') or returnObject.ownerId == authentication.name")
    public BankAccount getBankAccountById(@PathVariable String id) {
        return ebankService.getBankAccountById(id);
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasRole('ADVISOR')")
    public BankAccount save(@RequestBody BankAccount bankAccount) {
        return ebankService.save(bankAccount);
    }
}
