package com.example.creditservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CreditControllerTest {
    private final CreditRepository repository = mock(CreditRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final CreditController controller = new CreditController(repository, kafka, JsonMapper.builder().build());

    @BeforeEach
    void setUp() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(new CompletableFuture<>());
    }

    @Test
    void anotherClientCannotReadTheRequest() {
        CreditRequest credit = submitted("client-a", "TELEGRAM");
        assertEquals(403, status(() -> controller.one(credit.getReference(), jwt("client-b"),
                new TestingAuthenticationToken("client-b", null, "ROLE_CLIENT"))));
        assertSame(credit, controller.one(credit.getReference(), jwt("client-a"),
                new TestingAuthenticationToken("client-a", null, "ROLE_CLIENT")));
    }

    @Test
    void aDecisionCannotBeChanged() {
        CreditRequest credit = submitted("client-a", "ANGULAR");
        assertEquals("PENDING", credit.getStatus());
        controller.decide(credit.getReference(), new CreditController.Decision(true, "Dossier complet"));
        assertEquals("ACCEPTED", credit.getStatus());
        assertEquals(409, status(() -> controller.decide(credit.getReference(),
                new CreditController.Decision(false, "Autre motif"))));
        assertEquals("Dossier complet", credit.getReason());
    }

    @Test
    void theReasonIsRequired() {
        CreditRequest credit = submitted("client-a", "ANGULAR");
        assertEquals(400, status(() -> controller.decide(credit.getReference(), new CreditController.Decision(true, " "))));
    }

    @Test
    void bothChannelsUseTheSameValidation() {
        assertEquals(400, status(() -> controller.submit("client-a",
                new CreditController.NewCredit(BigDecimal.ZERO, 12), "TELEGRAM")));
        verify(repository, never()).save(any());
    }

    private CreditRequest submitted(String clientId, String channel) {
        CreditRequest credit = controller.submit(clientId,
                new CreditController.NewCredit(new BigDecimal("50000"), 24), channel);
        when(repository.findById(credit.getReference())).thenReturn(Optional.of(credit));
        return credit;
    }

    private static int status(org.junit.jupiter.api.function.Executable call) {
        return assertThrows(ResponseStatusException.class, call).getStatusCode().value();
    }

    private static Jwt jwt(String subject) {
        return Jwt.withTokenValue("test").header("alg", "none").subject(subject).build();
    }
}
