package com.example.relevesservice;

import com.example.relevesservice.batch.StatementLauncher;
import com.example.relevesservice.ebank.BatchToken;
import com.example.relevesservice.ebank.EbankClient;
import com.example.relevesservice.ebank.OperationDto;
import com.example.relevesservice.statement.StatementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Runs the real job twice for the same month, with ebank-service and Keycloak replaced by mocks. */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.batch.job.enabled=false",
        "spring.batch.jdbc.initialize-schema=always",
        "spring.datasource.url=jdbc:h2:mem:statements-test",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/ebank/protocol/openid-connect/certs"
})
class StatementJobTest {
    @MockitoBean EbankClient ebank;
    @MockitoBean BatchToken token;
    @Autowired StatementLauncher launcher;
    @Autowired StatementRepository repository;

    @Test
    void aSecondRunCreatesNoDuplicate() {
        when(token.authorization()).thenReturn("Bearer test");
        when(ebank.operations(eq("2026-11"), any())).thenReturn(List.of(
                new OperationDto(1L, "ACC-1", "a", "CREDIT", new BigDecimal("100.00"), new BigDecimal("150.00"), "2026-11-02T10:00:00Z"),
                new OperationDto(2L, "ACC-2", "b", "DEBIT", new BigDecimal("20.00"), new BigDecimal("80.00"), "2026-11-03T10:00:00Z")));

        assertTrue(launcher.run(YearMonth.of(2026, 11)));
        assertTrue(launcher.run(YearMonth.of(2026, 11)));

        assertEquals(2, repository.count());
        var statement = repository.findByAccountIdAndMonth("ACC-1", "2026-11").orElseThrow();
        assertEquals(0, new BigDecimal("50.00").compareTo(statement.getOpeningBalance()));
        assertEquals(1, statement.getLines().size());
    }
}
