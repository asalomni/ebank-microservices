package com.example.ebankservice.services;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.feign.CustomerClientFallback;
import com.example.ebankservice.feign.CustomerRestClient;
import com.example.ebankservice.model.Customer;
import com.example.ebankservice.model.OperationView;
import com.example.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

@Service
public class EbankService {

    private final BankAccountRepository accountRepository;
    private final OperationService operationService;
    private final CustomerRestClient customerRestClient;

    public EbankService(BankAccountRepository accountRepository, OperationService operationService,
                        CustomerRestClient customerRestClient) {
        this.accountRepository = accountRepository;
        this.operationService = operationService;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(description = "Get all bank accounts with their customers")
    public List<BankAccount> getAllBankAccounts() {
        return accountRepository.findAll().stream().map(this::withCustomer).toList();
    }

    public List<BankAccount> getAccountsOf(String ownerId) {
        return accountRepository.findByOwnerId(ownerId).stream().map(this::withCustomer).toList();
    }

    @McpTool(description = "Get a bank account by id")
    public BankAccount getBankAccountById(@McpToolParam(description = "The bank account id") String id) {
        return accountRepository.findById(id)
                .map(this::withCustomer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @McpTool(description = "Get the operations of a bank account for one month")
    public List<OperationView> getOperations(
            @McpToolParam(description = "The bank account id") String accountId,
            @McpToolParam(description = "The month, for example 2026-11") String month) {
        return operationService.ofAccount(accountId, YearMonth.parse(month));
    }

    @McpTool(description = "Save a new bank account (type, balance, customerId)")
    public BankAccount save(@McpToolParam(description = "The bank account to save") BankAccount bankAccount) {
        Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId(), authorization());
        if (CustomerClientFallback.UNAVAILABLE.equals(customer.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown customer, or customer-service is unavailable");
        }
        if (bankAccount.getBalance() == null) bankAccount.setBalance(BigDecimal.ZERO);
        if (bankAccount.getBalance().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The balance cannot be negative");
        }
        bankAccount.setId("ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        bankAccount.setCreatedAt(Instant.now());
        bankAccount.setOwnerId(customer.getOwnerId());
        return accountRepository.save(bankAccount);
    }

    private BankAccount withCustomer(BankAccount account) {
        account.setCustomer(customerRestClient.getCustomerById(account.getCustomerId(), authorization()));
        return account;
    }

    /** Token of the current user, forwarded to customer-service. */
    private static String authorization() {
        return SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt
                ? "Bearer " + jwt.getToken().getTokenValue() : null;
    }
}
